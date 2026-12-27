"""Download the small language model that compares meanings.

all-MiniLM-L6-v2, Apache 2.0, 23 MB, from huggingface.co/sentence-transformers.
Run from nlp/:  python scripts/fetch_model.py
"""
import hashlib
import urllib.request
from pathlib import Path

# A fixed version, so everyone gets the same results
SOURCE = (
    "https://huggingface.co/sentence-transformers/all-MiniLM-L6-v2/resolve/"
    "1110a243fdf4706b3f48f1d95db1a4f5529b4d41/"
)
FILES = {
    "model.onnx": ("onnx/model_quint8_avx2.onnx", "b941bf19f1f1283680f449fa6a7336bb5600bdcd5f84d10ddc5cd72218a0fd21"),
    "tokenizer.json": ("tokenizer.json", "be50c3628f2bf5bb5e3a7f17b1f74611b2561a3a27eeab05e5aa30f411572037"),
}
MODEL = Path(__file__).resolve().parent.parent / "data" / "model"


def main():
    MODEL.mkdir(parents=True, exist_ok=True)
    for name, (path, checksum) in FILES.items():
        target = MODEL / name
        if target.exists():
            continue
        part = target.with_suffix(".part")
        urllib.request.urlretrieve(SOURCE + path, part)
        if hashlib.sha256(part.read_bytes()).hexdigest() != checksum:
            part.unlink()
            raise SystemExit(f"{name} isn't the expected file, so it wasn't kept")
        part.replace(target)
        print(f"Saved {name}")


if __name__ == "__main__":
    main()
