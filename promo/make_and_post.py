"""Make a 15-20s vertical promo from your own app recordings and post it to
YouTube Shorts, Instagram Reels and a Facebook Page.
A platform is skipped if its keys are missing."""
import json, os, random, re, shutil, subprocess, sys, textwrap, time
from pathlib import Path
import requests

env = lambda k, d="": os.environ.get(k, "").strip() or d
OUT = Path("build_short"); OUT.mkdir(exist_ok=True)
FINAL = OUT / "short_promo.mp4"
PLAY_URL = "https://play.google.com/store/apps/details?id=com.mayank.studyflow"
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
GRAPH = "https://graph.facebook.com/" + env("GRAPH_VERSION", "v25.0")

FEATURES = ["blocks Instagram Reels and YouTube Shorts while you study",
            "Pomodoro and focus timer", "XP streak shields",
            "study insights and focus heatmap", "exam countdown",
            "floating mini timer with a to-do list"]
STYLES = ["a blunt question to the student", "a relatable 2 AM confession",
          "a before vs after contrast", "a 'POV:' situation",
          "a challenge to study 25 minutes"]

def run(*cmd):
    r = subprocess.run([str(c) for c in cmd], capture_output=True, text=True)
    if r.returncode:
        raise RuntimeError(f"{cmd[0]} failed:\n{r.stderr[-1500:]}")
    return r.stdout

def duration(path):
    return float(run("ffprobe", "-v", "error", "-show_entries", "format=duration",
                     "-of", "default=nw=1:nk=1", path))

def make_plan():
    prompt = f"""Write a 15-20 second vertical video ad for the Android study app StudyFlow
(students preparing for JEE, NEET, boards, college).
Feature to focus on today: {random.choice(FEATURES)}.
Opening style: {random.choice(STYLES)}.
Rules: only claim the features listed here: {FEATURES}. No invented numbers, ratings,
results or testimonials. Exactly 4 scenes. Scene 1 is a hook under 8 words.
Each narration under 12 words. Each caption under 6 words, no emoji.
Return JSON: {{"title": "under 60 chars", "description": "2 lines plus hashtags",
"scenes": [{{"narration": "", "caption": ""}}]}}"""
    model = env("GEMINI_MODEL", "gemini-flash-latest")
    r = requests.post(
        f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent",
        headers={"x-goog-api-key": os.environ["GEMINI_API_KEY"]},
        json={"contents": [{"parts": [{"text": prompt}]}],
              "generationConfig": {"responseMimeType": "application/json"}},
        timeout=90)
    r.raise_for_status()
    return json.loads(r.json()["candidates"][0]["content"]["parts"][0]["text"])

def speak(text, out):
    run("edge-tts", "--voice", env("VOICE", "en-IN-PrabhatNeural"), "--rate=+8%",
        "--text", text, "--write-media", out)

def text_filter(text, name, size, y, color):
    """One drawtext per line, read from a file so quotes and % need no escaping."""
    clean = text.encode("ascii", "ignore").decode().strip()
    parts = []
    for i, line in enumerate(textwrap.wrap(clean, int(900 / (size * 0.68)))[:3]):
        f = OUT / f"{name}_{i}.txt"; f.write_text(line)
        parts.append(f"drawtext=fontfile={FONT}:textfile={f}:expansion=none:fontsize={size}:"
                     f"fontcolor={color}:borderw=6:bordercolor=black:"
                     f"x=(w-text_w)/2:y={y + i * int(size * 1.3)}")
    return parts

def render(plan):
    clips = sorted(p for p in Path("promo_assets/app").glob("*")
                   if p.suffix.lower() in (".mp4", ".mov", ".webm"))
    if not clips:
        sys.exit("Put your app screen recordings in promo_assets/app/ first.")
    random.shuffle(clips)
    scenes = []
    for i, sc in enumerate(plan["scenes"][:4]):
        voice, out = OUT / f"voice_{i}.mp3", OUT / f"scene_{i}.mp4"
        speak(sc["narration"], voice)
        dur = duration(voice) + 0.25
        texts = text_filter(sc["caption"], f"cap{i}", 72 if i == 0 else 62, 130,
                            "#FFD166")
        texts += text_filter("StudyFlow - free on Play Store", f"cta{i}", 38, 1810, "white")
        vf = ("[0:v]split[a][b];"
              "[a]scale=1080:1920:force_original_aspect_ratio=increase,crop=1080:1920,"
              "boxblur=30:5,eq=brightness=-0.15[bg];"
              "[b]scale=900:1400:force_original_aspect_ratio=decrease[fg];"
              "[bg][fg]overlay=(W-w)/2:370," + ",".join(texts) +
              ",fps=30,setsar=1,format=yuv420p[v]")
        run("ffmpeg", "-y", "-stream_loop", "-1", "-i", clips[i % len(clips)], "-i", voice,
            "-filter_complex", vf, "-map", "[v]", "-map", "1:a", "-t", f"{dur:.2f}",
            "-af", "apad", "-c:v", "libx264", "-crf", "21", "-preset", "veryfast",
            "-c:a", "aac", "-ar", "44100", "-ac", "2", out)
        scenes.append(out)
    listing = OUT / "list.txt"
    listing.write_text("".join(f"file '{p.name}'\n" for p in scenes))
    merged = OUT / "merged.mp4"
    run("ffmpeg", "-y", "-f", "concat", "-safe", "0", "-i", listing, "-c", "copy", merged)
    music = list(Path("promo_assets/music").glob("*.mp3"))
    if music:
        run("ffmpeg", "-y", "-i", merged, "-stream_loop", "-1", "-i", random.choice(music),
            "-filter_complex",
            "[1:a]volume=0.12[m];[0:a][m]amix=inputs=2:duration=first[a]",
            "-map", "0:v", "-map", "[a]", "-c:v", "copy", "-c:a", "aac",
            "-movflags", "+faststart", FINAL)
    else:
        run("ffmpeg", "-y", "-i", merged, "-c", "copy", "-movflags", "+faststart", FINAL)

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
    res = build("youtube", "v3", credentials=creds).videos().insert(
        part="snippet,status",
        body={"snippet": {"title": plan["title"][:95], "description": caption,
                          "categoryId": "27"},
              "status": {"privacyStatus": "public", "selfDeclaredMadeForKids": False,
                         "containsSyntheticMedia": True}},
        media_body=MediaFileUpload(str(FINAL), mimetype="video/mp4", resumable=True)
    ).execute()
    print("YouTube:", res["id"], res["status"]["privacyStatus"])

def instagram(plan, caption):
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
        "video_state": "PUBLISHED", "description": caption}))
    print("Facebook: sent", start["video_id"])

def main():
    plan = make_plan()
    render(plan)
    print(f"Video ready: {FINAL} ({duration(FINAL):.1f}s)")
    if env("DRY_RUN") == "true":
        return print("Dry run: nothing posted.")
    caption = f"{plan['description']}\n\nDownload StudyFlow: {PLAY_URL}"
    targets = [(youtube, "YT_REFRESH_TOKEN"), (instagram, "IG_USER_ID"),
               (facebook, "FB_PAGE_ID")]
    failed, tried = [], 0
    for post, key in targets:
        if not env(key):
            print(f"{post.__name__}: skipped, {key} not set"); continue
        tried += 1
        try:
            post(plan, caption)
        except Exception as e:  # one platform failing must not stop the others
            print(f"{post.__name__} failed: {e}"); failed.append(post.__name__)
    if failed or not tried:
        sys.exit(f"Not posted: {failed or 'no platform keys set'}")

if __name__ == "__main__":
    main()
    
