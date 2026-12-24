import re

text = "[00:10.00]<00:10.00>I <00:10.30>really <00:10.70>love <00:11.10>this <00:11.40>song"
lineRegex = re.compile(r"\[(\d{2,}):(\d{2})\.(\d{2,3})\](.*)")
wordRegex = re.compile(r"<(\d{2,}):(\d{2})\.(\d{2,3})>([^<]*)")

m = lineRegex.match(text)
if m:
    print(m.groups())
    rest = m.group(4)
    words = wordRegex.findall(rest)
    for w in words:
        print(w)
