"""Make a vertical promo from your own app recordings and post it to YouTube
Shorts, Instagram Reels and a Facebook Page. A platform is skipped if its keys are missing."""
import json, os, random, subprocess, sys, time
from pathlib import Path
import requests

env = lambda k, d="": os.environ.get(k, "").strip() or d
OUT = Path("build_short"); OUT.mkdir(exist_ok=True)
FINAL = OUT / "short_promo.mp4"
PLAY_URL = "https://play.google.com/store/apps/details?id=com.mayank.studyflow"
GRAPH = "https://graph.facebook.com/" + env("GRAPH_VERSION", "v25.0")

LANGUAGE = env("LANGUAGE_CHOICE", "hinglish")
LENGTH = int(env("LENGTH", "20"))
TOPIC = env("TOPIC", "auto")
TONE = env("TONE", "auto")
T = 0.25  # transition seconds

TOPICS = {"reels_blocker": "blocks Instagram Reels and YouTube Shorts while you study",
          "timer": "Pomodoro and focus timer", "streaks": "XP streak shields",
          "insights": "study insights and focus heatmap", "exam_countdown": "exam countdown",
          "mini_timer": "floating mini timer with a to-do list"}
TONES = {"relatable": "a relatable 2 AM confession", "strict": "a strict but caring senior",
         "funny": "light, self-aware humour", "motivational": "calm, serious motivation",
         "story": "a tiny story with a turning point"}
VOICES = {("english", "male"): "en-IN-PrabhatNeural", ("english", "female"): "en-IN-NeerjaNeural",
          ("hinglish", "male"): "hi-IN-MadhurNeural", ("hinglish", "female"): "hi-IN-SwaraNeural"}
COLOURS = {"yellow": "&H0000D7FF", "violet": "&H00FF9BC4", "green": "&H0066FF66"}


def run(*cmd):
    r = subprocess.run([str(c) for c in cmd], capture_output=True, text=True)
    if r.returncode:
        raise RuntimeError(f"{cmd[0]} failed:\n{r.stderr[-2000:]}")
    return r.stdout


def duration(path):
    return float(run("ffprobe", "-v", "error", "-show_entries", "format=duration",
                     "-of", "default=nw=1:nk=1", path))


def media():
    files = sorted(p for p in Path("promo_assets/app").glob("*")
                   if p.suffix.lower() in (".mp4", ".mov", ".webm", ".png", ".jpg", ".jpeg"))
    if not files:
        sys.exit("ERROR: promo_assets/app/ is empty. Add screen recordings or screenshots of your app.")
    random.shuffle(files)
    return files


def stock_clip():
    """A free Pixabay clip for the opening hook; None if unavailable."""
    if not env("PIXABAY_API_KEY"):
        return None
    try:
        r = requests.get("https://pixabay.com/api/videos/", timeout=30,
                         params={"key": env("PIXABAY_API_KEY"), "q": "student studying",
                                 "safesearch": "true", "per_page": 20})
        r.raise_for_status()
        sizes = random.choice(r.json()["hits"])["videos"]
        link = sizes["medium"]["url"] or sizes["small"]["url"]
        raw, out = OUT / "stock_raw.mp4", OUT / "stock.mp4"
        raw.write_bytes(requests.get(link, timeout=120).content)
        run("ffmpeg", "-y", "-i", raw, "-vf", "crop='min(iw,ih*9/16)':ih", "-an", out)
        return out
    except Exception as e:  # never print the URL, it holds the key
        print("Stock clip skipped:", type(e).__name__)
        return None


def make_plan():
    if not env("GEMINI_API_KEY"):
        sys.exit("ERROR: secret GEMINI_API_KEY is missing.")
    scenes = max(4, round(LENGTH / 4.5))
    feature = TOPICS.get(TOPIC) or random.choice(list(TOPICS.values()))
    tone = TONES.get(TONE) or random.choice(list(TONES.values()))
    language = ("natural Hinglish. In 'voice' write Hindi words in Devanagari and English words "
                "in English. In 'caption' write the SAME sentence in Roman letters only"
                if LANGUAGE == "hinglish" else
                "simple Indian English. 'voice' and 'caption' are the same sentence")
    prompt = f"""You are a top short-form ad writer. Write a vertical video ad of about {LENGTH}
seconds for the Android study app StudyFlow (JEE, NEET, board and college students).
Main feature: {feature}. Tone: {tone}. Language: {language}.
Structure: hook (a painful, specific moment that stops scrolling), tension, the app as the
turn, the feature shown in action, then a clear call to install.
Silently draft 5 hooks and use only the strongest. One idea only. Short spoken sentences.
Exactly {scenes} scenes, about {round(LENGTH * 2.3)} words in total.
Only claim features from this list: {list(TOPICS.values())}. No invented numbers, ratings,
results or testimonials. No emoji in voice or caption.
Return JSON: {{"title": "under 60 chars", "description": "an engaging 3-4 line description with a call to install, then 5 hashtags; no links",
"hook": "on-screen headline, max 5 words, Roman letters",
"scenes": [{{"voice": "", "caption": ""}}]}}"""
    model = env("GEMINI_MODEL", "gemini-flash-latest")
    for attempt in range(3):
        r = requests.post(
            f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent",
            headers={"x-goog-api-key": env("GEMINI_API_KEY")},
            json={"contents": [{"parts": [{"text": prompt}]}],
                  "generationConfig": {"responseMimeType": "application/json"}},
            timeout=120)
        if r.ok:
            return json.loads(r.json()["candidates"][0]["content"]["parts"][0]["text"])
        if r.status_code not in (429, 500, 503):
            break
        time.sleep(30)
    sys.exit(f"ERROR from Gemini: HTTP {r.status_code}: {r.text[:400]}")


def speak(text, out):
    voice = VOICES[(LANGUAGE, env("VOICE_GENDER", "male"))]
    raw = out.with_suffix(".mp3")
    for attempt in range(3):
        try:
            run("edge-tts", "--voice", voice, "--rate=+10%", "--text", text, "--write-media", raw)
            break
        except RuntimeError:
            if attempt == 2:
                raise
            time.sleep(10)
    trim = "silenceremove=start_periods=1:start_threshold=-45dB"
    run("ffmpeg", "-y", "-i", raw, "-af", f"{trim},areverse,{trim},areverse", "-ar", "44100", out)


def scene(i, src, dur, out):
    """Blurred backdrop, framed app screen in the middle, slow push in or out."""
    still = src.suffix.lower() in (".png", ".jpg", ".jpeg")
    loop = ["-loop", "1"] if still else ["-stream_loop", "-1"]
    p = f"min(t/{dur:.2f},1)"
    zoom = f"(1+0.08*{p})" if i % 2 == 0 else f"(1.08-0.08*{p})"
    vf = ("[0:v]fps=30,split[a][b];"
          "[a]scale=1080:1920:force_original_aspect_ratio=increase,crop=1080:1920,"
          "gblur=sigma=35,eq=brightness=-0.25:saturation=1.3[bg];"
          "[b]scale=760:1600:force_original_aspect_ratio=decrease,"
          "pad=iw+16:ih+16:8:8:color=0x8B5CF6,"
          f"scale=w='trunc(iw*{zoom}/2)*2':h=-2:eval=frame[fg];"
          "[bg][fg]overlay=(W-w)/2:(H-h)/2,setsar=1,format=yuv420p[v]")
    run("ffmpeg", "-y", *loop, "-i", src, "-filter_complex", vf, "-map", "[v]",
        "-t", f"{dur:.3f}", "-r", "30", "-an", "-c:v", "libx264", "-crf", "18",
        "-preset", "veryfast", out)


def stamp(t):
    return f"{int(t // 3600)}:{int(t % 3600 // 60):02d}:{t % 60:05.2f}"


def clean(text):
    return text.replace("{", "").replace("}", "").replace("\\", "").replace("\n", " ").strip()


def subtitles(plan, starts, lengths, total):
    """Three words at a time, the spoken word highlighted and popping."""
    hi = COLOURS[env("CAPTION_COLOUR", "yellow")]
    head = """[Script Info]
ScriptType: v4.00+
PlayResX: 1080
PlayResY: 1920

[V4+ Styles]
Format: Name, Fontname, Fontsize, PrimaryColour, OutlineColour, BackColour, Bold, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV
Style: Cap,Montserrat,82,&H00FFFFFF,&H00000000,&H80000000,-1,1,7,3,2,70,70,430
Style: Hook,Montserrat,96,&H00FFFFFF,&H00A5246D,&H80000000,-1,3,18,0,8,60,60,130
Style: End,Montserrat,66,&H00FFFFFF,&H00A5246D,&H80000000,-1,3,20,0,2,60,60,150

[Events]
Format: Layer, Start, End, Style, Text
"""
    rows = []
    pop = r"{\fad(120,120)\fscx70\fscy70\t(0,180,\fscx100\fscy100)}"
    rows.append(f"Dialogue: 1,{stamp(0)},{stamp(lengths[0])},Hook,{pop}{clean(plan['hook']).upper()}")
    for sc, start, length in zip(plan["scenes"], starts, lengths):
        words = clean(sc["caption"]).upper().split()
        if not words:
            continue
        weight = [len(w) + 2 for w in words]
        t = start
        for n, w in enumerate(words):
            d = length * weight[n] / sum(weight)
            base = n - n % 3
            line = " ".join(f"{{\\c{hi}\\fscx112\\fscy112}}{x}{{\\r}}" if base + k == n else x
                            for k, x in enumerate(words[base:base + 3]))
            rows.append(f"Dialogue: 0,{stamp(t)},{stamp(t + d)},Cap,{line}")
            t += d
    rows.append(f"Dialogue: 1,{stamp(total - 2.2)},{stamp(total)},End,{pop}StudyFlow - Play Store")
    (OUT / "captions.ass").write_text(head + "\n".join(rows) + "\n")


def render(plan):
    files = media()
    voices, lengths = [], []
    for i, sc in enumerate(plan["scenes"]):
        wav = OUT / f"voice_{i}.wav"
        speak(sc["voice"], wav)
        voices.append(wav); lengths.append(duration(wav))
    # nudge the speaking speed towards the chosen length
    pad = 0.35
    want = LENGTH - len(voices) * pad
    tempo = min(1.15, max(0.92, sum(lengths) / want))
    for i, wav in enumerate(voices):
        fast = OUT / f"voice_{i}_t.wav"
        run("ffmpeg", "-y", "-i", wav, "-af", f"atempo={tempo:.3f}", fast)
        voices[i], lengths[i] = fast, duration(fast)

    videos, starts, offset = [], [], 0.0
    for i, length in enumerate(lengths):
        out = OUT / f"scene_{i}.mp4"
        stock = stock_clip() if i == 0 else None
        scene(i, stock or files[(i - 1) % len(files)], length + pad + T, out)
        videos.append(out); starts.append(offset); offset += length + pad
    total = offset + T
    subtitles(plan, starts, lengths, total)

    inputs, graph, last, n = [], [], "0:v", len(videos)
    for v in videos + voices:
        inputs += ["-i", v]
    effects = ["slideleft", "smoothup", "circleopen", "fadewhite", "slideup", "zoomin"]
    for i in range(1, n):
        graph.append(f"[{last}][{i}:v]xfade=transition={effects[(i - 1) % len(effects)]}:"
                     f"duration={T}:offset={starts[i]:.3f}[x{i}]")
        last = f"x{i}"
    graph.append(f"color=c=0x8B5CF6:s=1080x14:r=30:d={total:.2f}[bar]")
    graph.append(f"[{last}][bar]overlay=x='-W+W*t/{total:.2f}':y=H-14:shortest=1,"
                 f"ass={OUT / 'captions.ass'},format=yuv420p[v]")
    for i in range(n):
        ms = int(starts[i] * 1000)
        graph.append(f"[{n + i}:a]adelay={ms}:all=1[a{i}]")
    graph.append("".join(f"[a{i}]" for i in range(n)) + f"amix=inputs={n}:normalize=0,apad[speech]")

    mood = env("MUSIC", "energetic")
    music = [] if mood == "none" else (list(Path("promo_assets/music", mood).glob("*.mp3"))
                                      or list(Path("promo_assets/music").glob("*.mp3")))
    if music:
        inputs += ["-stream_loop", "-1", "-i", random.choice(music)]
        graph.append("[speech]asplit[s1][s2]")
        graph.append(f"[{2 * n}:a]volume=0.25[m]")
        graph.append("[m][s2]sidechaincompress=threshold=0.03:ratio=8:release=300[duck]")
        graph.append("[s1][duck]amix=inputs=2:normalize=0[mix]")
    else:
        graph.append("[speech]anull[mix]")
    graph.append("[mix]loudnorm=I=-14:TP=-1.5[a]")
    run("ffmpeg", "-y", *inputs, "-filter_complex", ";".join(graph), "-map", "[v]", "-map", "[a]",
        "-t", f"{total:.2f}", "-c:v", "libx264", "-crf", "20", "-preset", "medium",
        "-c:a", "aac", "-b:a", "192k", "-ar", "44100", "-movflags", "+faststart", FINAL)


def check(r):
    if not r.ok:  # print the API's reason, never the request (it holds tokens)
        raise RuntimeError(f"HTTP {r.status_code}: {r.text[:500]}")
    return r.json()

def upload_bytes(url, token):
    return check(requests.post(url, data=FINAL.read_bytes(), timeout=600, headers={
        "Authorization": f"OAuth {token}", "offset": "0",
        "file_size": str(FINAL.stat().st_size)}))

def youtube(plan, caption):
    from google.oauth2.credentials import Credentials
    from googleapiclient.discovery import build
    from googleapiclient.http import MediaFileUpload
    creds = Credentials(None, refresh_token=env("YT_REFRESH_TOKEN"),
                        token_uri="https://oauth2.googleapis.com/token",
                        client_id=env("YT_CLIENT_ID"), client_secret=env("YT_CLIENT_SECRET"))
    yt = build("youtube", "v3", credentials=creds)
    res = yt.videos().insert(
        part="snippet,status",
        body={"snippet": {"title": plan["title"][:95], "description": caption,
                          "categoryId": "27"},
              "status": {"privacyStatus": env("VISIBILITY", "private"), "selfDeclaredMadeForKids": False,
                         "containsSyntheticMedia": True}},
        media_body=MediaFileUpload(str(FINAL), mimetype="video/mp4", resumable=True)
    ).execute()
    print("YouTube:", res["id"], res["status"]["privacyStatus"])
    if res["status"]["privacyStatus"] == "public":
        text = f"Try StudyFlow here: {PLAY_URL}\nWhich app distracts you the most while studying?"
        try:
            yt.commentThreads().insert(part="snippet", body={"snippet": {
                "videoId": res["id"],
                "topLevelComment": {"snippet": {"textOriginal": text}}}}).execute()
            print("YouTube comment added. Pin it in the YouTube app.")
        except Exception as e:  # the video is already up, so don't fail the run
            print("YouTube comment not added:", e)

def instagram(plan, caption):
    if env("VISIBILITY", "private") != "public":
        return print("Instagram: skipped, it has no private posting option")
    ig, token = env("IG_USER_ID"), env("META_PAGE_TOKEN")
    auth = {"Authorization": f"Bearer {token}"}
    box = check(requests.post(f"{GRAPH}/{ig}/media", headers=auth, timeout=60, data={
        "media_type": "REELS", "upload_type": "resumable", "caption": caption}))
    upload_bytes(box["uri"], token)
    for _ in range(40):
        time.sleep(15)
        status = check(requests.get(f"{GRAPH}/{box['id']}", headers=auth, timeout=60,
                                    params={"fields": "status_code"}))["status_code"]
        if status == "FINISHED":
            break
        if status in ("ERROR", "EXPIRED"):
            raise RuntimeError("Instagram processing " + status)
    else:
        raise RuntimeError("Instagram processing timed out")
    res = check(requests.post(f"{GRAPH}/{ig}/media_publish", headers=auth, timeout=60,
                              data={"creation_id": box["id"]}))
    print("Instagram:", res["id"])

def facebook(plan, caption):
    token = env("META_PAGE_TOKEN")
    url = f"{GRAPH}/{env('FB_PAGE_ID')}/video_reels"
    auth = {"Authorization": f"Bearer {token}"}
    start = check(requests.post(url, headers=auth, data={"upload_phase": "start"}, timeout=60))
    upload_bytes(start["upload_url"], token)
    check(requests.post(url, headers=auth, timeout=60, data={
        "upload_phase": "finish", "video_id": start["video_id"],
        "video_state": "PUBLISHED" if env("VISIBILITY") == "public" else "DRAFT", "description": caption}))
    print("Facebook: sent", start["video_id"])

def main():
    media()  # fail early, before using any API
    plan = make_plan()
    (OUT / "script.json").write_text(json.dumps(plan, ensure_ascii=False, indent=2))
    print(json.dumps(plan, ensure_ascii=False, indent=2))
    render(plan)
    print(f"Video ready: {FINAL} ({duration(FINAL):.1f}s)")
    if env("DRY_RUN") == "true":
        return print("Dry run: nothing posted.")
    caption = f"Download StudyFlow: {PLAY_URL}\n\n{plan['description']}"
    chosen = env("PLATFORMS", "all")
    targets = [(youtube, "YT_REFRESH_TOKEN"), (instagram, "IG_USER_ID"), (facebook, "FB_PAGE_ID")]
    failed, tried = [], 0
    for post, key in targets:
        if chosen not in ("all", post.__name__):
            continue
        if not env(key):
            print(f"{post.__name__}: skipped, {key} not set"); continue
        tried += 1
        try:
            post(plan, caption)
        except Exception as e:  # one platform failing must not stop the others
            print(f"{post.__name__} failed: {e}"); failed.append(post.__name__)
    if failed or not tried:
        sys.exit(f"ERROR: not posted: {failed or 'no platform keys set'}")


if __name__ == "__main__":
    main()
