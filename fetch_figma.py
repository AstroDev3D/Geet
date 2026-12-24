import urllib.request
req = urllib.request.Request("https://www.figma.com/file/w928g3ohqP0vYvBmi7h31V", headers={'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)'})
try:
    html = urllib.request.urlopen(req).read().decode('utf-8')
    with open("figma.html", "w") as f:
        f.write(html)
    print("Downloaded")
except Exception as e:
    print(e)
