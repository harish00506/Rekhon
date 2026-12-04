#!/usr/bin/env python3
"""Collect a candidate model's replies to the verbaliser's real prompts (ADR-0079, ADR-0080).

Why:    `ai/eval/verbaliser-eval.json` holds frozen replies, so it measures the sanitiser and says
        nothing about a model. To judge a candidate, the model has to answer the prompts the app would
        really send; `ModelTrialTest` writes those prompts and scores the answers.
What:   reads the prompts file `ModelTrialTest.writePrompts` produced, asks a local Ollama server for
        each model's reply, and writes `{label: {prompt_key: reply}}`.
Result: a replies file for `ModelTrialTest.scoreReplies`. Nothing leaves the machine: Ollama runs the
        weights locally.
Changed: 2026-11-22 - created, to try Qwen2.5-1.5B against the 0.5B shipped in ADR-0079.

Two decoding modes per model:
  greedy   temperature 0, top-k 1 - what the app does (`MediaPipeLlmRuntime`), so this is the headline.
  sampled  temperature 0.7, several seeds - a stress test of how often the model *can* drift. The app
           never decodes this way, so it is reported separately and never as the app's accuracy.

The prompt is sent raw (no chat template), the way the app sends one string. Whether MediaPipe wraps it
in the model's chat template is not something this script can see, so treat the figures as a proxy for
the shipped runtime, not a measurement of it.

Usage:  python3 scripts/model_trial.py PROMPTS.json REPLIES.json MODEL_TAG [MODEL_TAG ...]
"""
import json
import sys
import urllib.request

HOST = "http://localhost:11434"
SAMPLED_SEEDS = (1, 2, 3, 4, 5)
MAX_TOKENS = 200


def generate(model, prompt, options):
    """Why: one place talks to Ollama. What: one raw completion. Input: model tag, prompt text, Ollama
    options dict. Output: the reply text, stripped."""
    body = json.dumps({"model": model, "prompt": prompt, "raw": True, "stream": False, "options": options}).encode()
    request = urllib.request.Request(f"{HOST}/api/generate", body, {"Content-Type": "application/json"})
    with urllib.request.urlopen(request, timeout=300) as response:
        return json.load(response)["response"].strip()


def greedy_options():
    """Why: matches the app's decoder. What: the options for temperature 0, top-k 1. Output: dict."""
    return {"temperature": 0, "top_k": 1, "seed": 0, "num_predict": MAX_TOKENS}


def sampled_options(seed):
    """Why: a stress test needs varied but reproducible draws. Input: seed. Output: options dict."""
    return {"temperature": 0.7, "top_k": 40, "seed": seed, "num_predict": MAX_TOKENS}


def collect(prompts, model):
    """What: every label for one model - 'greedy', and 'sampled-<seed>' for each seed.
    Input: the prompt records and a model tag. Output: {label: {prompt_key: reply}}."""
    runs = {f"{model} | greedy": greedy_options()}
    runs.update({f"{model} | sampled-{seed}": sampled_options(seed) for seed in SAMPLED_SEEDS})
    return {label: {p["key"]: generate(model, p["prompt"], options) for p in prompts} for label, options in runs.items()}


def main(argv):
    """What: runs every model over every prompt and writes the replies file. Output: exit code."""
    if len(argv) < 4:
        print(__doc__)
        return 2
    prompts = json.load(open(argv[1], encoding="utf-8"))
    replies = {}
    for model in argv[3:]:
        replies.update(collect(prompts, model))
        print(f"done: {model}", flush=True)
    json.dump(replies, open(argv[2], "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
