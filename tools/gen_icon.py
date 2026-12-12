"""
Generate Animal Breeder icon candidates on the owner's ComfyUI server (DreamShaper XL Turbo, as for Sorting Pipes).
Usage: python3 -I tools/gen_icon.py <out_dir>
"""
import json, sys, time, urllib.request, uuid

HOST = "http://192.168.1.121:8188"
NEG = "text, letters, watermark, logo, signature, blurry, photo, realistic animals, people, cluttered background, frame, border"
PROMPTS = {
    "C": "isometric game icon, a long narrow wooden feeding trough on short legs, filled to the brim with golden wheat grain, "
         "above the trough three red love hearts floating in the air like particles, rising upward, empty space between trough and hearts, "
         "stylised 3D render, soft warm light, dark teal gradient background, centered, clean",
    "D": "isometric blocky game icon, a rectangular wooden plank trough twice as long as it is wide, full of straw coloured feed, "
         "several small red pixel hearts hovering high above it, floating upward, cute, warm glow, dark background, centered",
}

def workflow(prompt, seed):
    return {
        "1": {"class_type": "CheckpointLoaderSimple", "inputs": {"ckpt_name": "DreamShaperXL_Turbo_v2_1.safetensors"}},
        "2": {"class_type": "CLIPTextEncode", "inputs": {"text": prompt, "clip": ["1", 1]}},
        "3": {"class_type": "CLIPTextEncode", "inputs": {"text": NEG, "clip": ["1", 1]}},
        "4": {"class_type": "EmptyLatentImage", "inputs": {"width": 1024, "height": 1024, "batch_size": 1}},
        "5": {"class_type": "KSampler", "inputs": {"seed": seed, "steps": 8, "cfg": 2.0, "sampler_name": "dpmpp_sde", "scheduler": "karras",
              "denoise": 1.0, "model": ["1", 0], "positive": ["2", 0], "negative": ["3", 0], "latent_image": ["4", 0]}},
        "6": {"class_type": "VAEDecode", "inputs": {"samples": ["5", 0], "vae": ["1", 2]}},
        "7": {"class_type": "SaveImage", "inputs": {"images": ["6", 0], "filename_prefix": "animal_breeder_icon"}},
    }

def post(path, data):
    req = urllib.request.Request(HOST + path, data=json.dumps(data).encode(), headers={"Content-Type": "application/json"})
    return json.load(urllib.request.urlopen(req))

out = sys.argv[1]
jobs = []
for key, prompt in PROMPTS.items():
    for seed in (41, 52, 63):
        r = post("/prompt", {"prompt": workflow(prompt, seed), "client_id": str(uuid.uuid4())})
        jobs.append((f"{key}_{seed}", r["prompt_id"]))
for name, pid in jobs:
    for _ in range(120):
        h = json.load(urllib.request.urlopen(f"{HOST}/history/{pid}"))
        if pid in h and h[pid].get("outputs"):
            img = h[pid]["outputs"]["7"]["images"][0]
            data = urllib.request.urlopen(f"{HOST}/view?filename={img['filename']}&subfolder={img['subfolder']}&type={img['type']}").read()
            open(f"{out}/{name}.png", "wb").write(data)
            print("saved", name)
            break
        time.sleep(2)
