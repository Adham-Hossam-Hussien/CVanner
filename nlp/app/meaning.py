"""Compares short phrases by meaning, with a small language model that runs on this computer."""
import hashlib
from pathlib import Path

import numpy as np
import onnxruntime
from tokenizers import Tokenizer, Truncation

MODEL = Path(__file__).resolve().parent.parent / "data" / "model"


class Meaning:
    def __init__(self, folder=MODEL):
        if not (folder / "model.onnx").exists():
            raise FileNotFoundError("The language model is missing. Run: python scripts/fetch_model.py")
        # Change the number when vectors() changes, so that stored results are made again
        self.version = "2:" + hashlib.sha256((folder / "model.onnx").read_bytes()).hexdigest()
        tokenizer = Tokenizer.from_file(str(folder / "tokenizer.json"))
        tokenizer.truncation = Truncation(max_length=32)
        tokenizer.padding = None
        self._tokenizer = tokenizer.compile()
        options = onnxruntime.SessionOptions()
        # Spreading one short phrase over several threads costs more than it saves
        options.intra_op_num_threads = 1
        self._session = onnxruntime.InferenceSession(
            str(folder / "model.onnx"), options, providers=["CPUExecutionProvider"]
        )

    def vectors(self, phrases):
        """One row per phrase. The product of two rows says how close they are, up to 1.

        Each phrase goes through the model alone. This compact model scores a phrase a little
        differently next to other phrases, and a skill must count the same in a CV and an offer.
        """
        result = np.empty((len(phrases), 384), dtype=np.float32)
        for row, phrase in enumerate(phrases):
            ids = np.array([self._tokenizer.encode(phrase.lower()).ids], dtype=np.int64)
            [states, *_] = self._session.run(
                None, {"input_ids": ids, "attention_mask": np.ones_like(ids), "token_type_ids": np.zeros_like(ids)}
            )
            mean = states[0].mean(axis=0)
            result[row] = mean / np.linalg.norm(mean)
        return result
