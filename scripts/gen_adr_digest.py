"""Generate the decision digest in 05-application-architecture.md from docs/adr/*.md.

Why:    the blueprint has to carry the argument behind each architectural decision, but
        restating an ADR by hand creates a second copy that drifts from the first.
What:   reads every ADR file, extracts its metadata, the bolded claims of its Decision,
        the alternatives it rejected and the costs it accepted, and emits markdown.
Result: a digest a PDF reader can follow without the repository, regenerable at will.
Changelog: 2026-10-23 — Created.
Input:  the ADR directory; a curated list of ids to render in full.
Output: markdown on stdout.
"""
import re
import sys
from pathlib import Path

DEEP = """0001 0003 0007 0008 0009 0010 0014 0016 0020 0022 0023 0024 0026 0028 0029 0030
0034 0036 0038 0043 0045 0046 0048 0049 0053 0057 0060 0063 0069 0075 0078 0081 0082""".split()


class Adr:
    """One parsed ADR file, exposing only what the digest renders."""

    HEAD = re.compile(r"^# ADR-(\d{4})\s+[—-]\s+(.*)$", re.M)

    def __init__(self, path):
        self.path = path
        self.text = path.read_text(encoding="utf-8")
        m = self.HEAD.search(self.text)
        self.id, self.title = (m.group(1), m.group(2).strip()) if m else (path.name[:4], path.stem)
        self.status = self._field(r"Status:") or "accepted"
        self.date = self._field(r"Date:") or "—"
        self.srs = self._field(r"SRS(?: refs?)?:") or "—"

    def _field(self, label):
        m = re.search(r"\*\*" + label + r"\*\*[ \t]*([^*]*?)(?=\n\s*\n|\n- \*\*|\n#|\*\*|\Z)",
                      self.text, re.S)
        if not m:
            return ""
        value = re.sub(r"\s+", " ", m.group(1)).strip().strip("·").strip().rstrip(",")
        return value

    def _section(self, pattern):
        m = re.search(r"^## " + pattern + r".*?$(.*?)(?=^## |\Z)", self.text, re.M | re.S)
        return m.group(1) if m else ""

    @staticmethod
    def _is_claim(text):
        """A claim is a statement, not an emphasised fragment of a sentence."""
        words = text.split()
        if len(words) >= 4:
            return True
        return len(text) >= 25 and len(words) >= 3

    LOCAL_LINK = re.compile(r"\]\((0\d{3}-[^)]+\.md)\)")

    @classmethod
    def _rebase_links(cls, text):
        """An ADR links its siblings relatively; the digest is read from another directory."""
        return cls.LOCAL_LINK.sub(r"](../adr/\1)", text)

    @staticmethod
    def _logical_lines(body):
        """One line per paragraph, bullet or heading, so a bold run that wraps still matches."""
        lines = []
        for block in re.split(r"\n\s*\n", body):
            block = block.strip("\n")
            if not block.strip():
                continue
            if re.match(r"^\s*(?:[-*+]\s|#{2,6}\s|\d+[.)]\s)", block):
                lines.extend(block.splitlines())
            else:
                lines.append(re.sub(r"\s+", " ", block))
        return lines

    @classmethod
    def _claims(cls, body, limit):
        """Each paragraph's bolded lead and each sub-heading — an ADR's claims in its own words."""
        out = []
        for line in cls._logical_lines(body):
            stripped = line.strip()
            head = re.match(r"#{3,4}\s+(?:\d+\s*[·.)]\s*)?(.+)$", stripped)
            if head:
                claim, tail = head.group(1).strip(), ""
            else:
                stripped = re.sub(r"^(?:[-*+]\s+|\d+[.)]\s+)", "", stripped)
                m = re.match(r"\*\*(?:\d+[.)]\s*)?(.+?)\*\*(.*)", stripped)
                if not m:
                    continue
                claim, tail = m.group(1).strip(), m.group(2)
            claim = cls._rebase_links(re.sub(r"\s+", " ", claim).strip().rstrip("."))
            if claim.lower() in ("good", "bad", "neutral") or not cls._is_claim(claim):
                continue
            verdict = ""
            tail = re.sub(r"\s+", " ", tail).strip()
            vm = re.match(r"(?:Rejected|Deferred|Accepted|Not done|Kept)\b.*", tail)
            if vm:
                verdict = re.split(r"(?<=[.!?])\s+(?=[A-Z])", vm.group(0))[0].strip().rstrip(".")
                verdict = cls._rebase_links(verdict[:140])
            out.append((claim, verdict))
            if len(out) >= limit:
                break
        return out

    def context_line(self):
        body = self._section("Context")
        for para in re.split(r"\n\s*\n", body):
            para = para.strip()
            if not para or para.startswith(("```", ">", "|", "-", "*")):
                continue
            para = re.sub(r"\s+", " ", para)
            # A paragraph that runs straight into a bullet list: keep only the lead-in.
            para = re.split(r"\s+[-*]\s+", para)[0]
            sentence = re.split(r"(?<=[.?])\s", para)[0].strip().rstrip(":")
            if len(sentence) < 30:
                continue
            return self._rebase_links(sentence + ("." if not sentence.endswith((".", "?")) else ""))
        return "—"

    def decisions(self):
        return self._claims(self._section("Decision"), 6)

    def alternatives(self):
        body = self._section("Alternatives(?: considered| rejected)?")
        if not body:
            body = self._section("Deferred.*")
        return self._claims(body, 4)

    @staticmethod
    def _bullets(body, limit):
        """Plain top-level bullets, one sentence each — the shape most Consequences use."""
        out, current = [], []
        for line in body.splitlines():
            if re.match(r"^[-*+]\s+", line):
                if current:
                    out.append(" ".join(current))
                current = [re.sub(r"^[-*+]\s+", "", line).strip()]
            elif current and line.startswith(("  ", "\t")) and line.strip():
                current.append(line.strip())
            elif current:
                out.append(" ".join(current))
                current = []
            if len(out) >= limit:
                break
        if current and len(out) < limit:
            out.append(" ".join(current))
        cleaned = []
        for item in out[:limit]:
            item = re.sub(r"\s+", " ", item).replace("**", "").strip()
            item = re.split(r"(?<=[.!?])\s+(?=[A-Z`])", item)[0].strip().rstrip(".")
            if len(item.split()) >= 4:
                cleaned.append((Adr._rebase_links(item), ""))
        return cleaned

    def costs(self):
        """What the decision cost: the Bad block where one exists, else what followed from it."""
        body = self._section("Consequences")
        bad = re.search(r"\*\*Bad\.?\*\*(.*?)(?=\*\*Neutral|\*\*Good|\Z)", body, re.S)
        if bad:
            claims = self._claims(bad.group(1), 3)
            if claims:
                return "What it costs", claims
            return "What it costs", self._bullets(bad.group(1), 3)
        return "What followed", self._bullets(body, 3)


class Digest:
    """Renders the parsed ADRs as the two subsections of §10."""

    def __init__(self, directory):
        self.adrs = sorted(
            (Adr(p) for p in Path(directory).glob("0*.md") if not p.name.startswith("0000")),
            key=lambda a: a.id,
        )

    def deep(self):
        lines = []
        for adr in self.adrs:
            if adr.id not in DEEP:
                continue
            lines.append("#### ADR-%s — %s" % (adr.id, adr.title))
            lines.append("")
            lines.append("| | |")
            lines.append("|---|---|")
            lines.append("| **Status** | %s, %s |" % (adr.status.lower(), adr.date))
            lines.append("| **Binds** | %s |" % adr.srs.replace("|", "/"))
            lines.append("| **Record** | [`docs/adr/%s`](../adr/%s) |" % (adr.path.name, adr.path.name))
            lines.append("")
            lines.append("**The problem.** %s" % adr.context_line())
            lines.append("")
            decisions = adr.decisions()
            if decisions:
                lines.append("**What was decided.**")
                lines.append("")
                for claim, _ in decisions:
                    lines.append("- %s." % claim)
                lines.append("")
            alts = adr.alternatives()
            if alts:
                lines.append("**What was turned down.**")
                lines.append("")
                for claim, verdict in alts:
                    lines.append("- %s%s" % (claim, (" — %s." % verdict) if verdict else "."))
                lines.append("")
            label, costs = adr.costs()
            if costs:
                lines.append("**%s.**" % label)
                lines.append("")
                for claim, _ in costs:
                    lines.append("- %s." % claim)
                lines.append("")
        return "\n".join(lines)

    def index(self):
        lines = ["| ADR | Date | Decision | Status |", "|---|---|---|---|"]
        for adr in self.adrs:
            title = adr.title.replace("|", "/")
            lines.append(
                "| [ADR-%s](../adr/%s) | %s | %s | %s |"
                % (adr.id, adr.path.name, adr.date, title, Adr._rebase_links(adr.status.lower()))
            )
        return "\n".join(lines)


if __name__ == "__main__":
    digest = Digest(sys.argv[1])
    print("<!--DEEP-->")
    print(digest.deep())
    print("<!--INDEX-->")
    print(digest.index())
    print("<!--COUNTS-->%d %d" % (len(digest.adrs), len(DEEP)))
