"""Train Yankı's on-device Turkish intent classifier. No external dataset or API."""
import os
for name in ("OMP_NUM_THREADS", "MKL_NUM_THREADS", "OPENBLAS_NUM_THREADS"):
    os.environ[name] = "1"
from pathlib import Path
import argparse
import hashlib
import random
import re
import struct
import numpy as np
from sklearn.feature_extraction.text import CountVectorizer
from sklearn.neural_network import MLPClassifier
from sklearn.preprocessing import normalize as unit

HERE = Path(__file__).resolve().parent
TARGET = HERE.parents[1]/'android/app/src/main/assets/yanki.nlp'
SEED = 7129
TURKISH = str.maketrans("ÇĞİIÖŞÜçğıöşüâîûÂÎÛ", "CGIIOSUcgiosuaiuAIU")

def fold(text):
    return ' '.join(re.findall(r'[a-z0-9]+', text.translate(TURKISH).lower()))

def features(text):
    for word in fold(text).split():
        if word.isdigit():
            word = '#'
        yield '=' + word
        bordered = '^' + word + '$'
        for n in (3, 4, 5):
            for i in range(len(bordered)-n+1):
                yield bordered[i:i+n]

def examples():
    result = {}
    for row in (HERE/'ornekler.txt').read_text(encoding='utf-8').splitlines():
        if not row or row.startswith('#'):
            continue
        name, *sentences = row.split('|')
        for sentence in sentences:
            sentence = fold(sentence)
            assert sentence and sentence not in result, sentence
            result[sentence] = name
    return result

def augment(samples):
    rng = random.Random(SEED)
    result = dict(samples)
    for text, label in samples.items():
        for _ in range(3):
            left = rng.choice(['', '', 'bana ', 'bir ', 'acaba ', 'lutfen ', 'yanki ', 'peki '])
            right = rng.choice(['', '', ' lutfen', ' bakalim simdi', ' simdi', ' hemen', ' ya', ' bana'])
            result.setdefault(left + text + right, label)
        # A single mistyped letter or space, like a keyboard or a recognizer.
        if len(text) >= 7:
            i = rng.randrange(1,len(text)-1)
            result.setdefault(text[:i] + text[i+1:], label)
            result.setdefault(text[:i] + text[i:i+2][::-1] + text[i+2:], label)
    return result

def quantize(a):
    scale = float(np.max(np.abs(a))) / 127
    return struct.pack('<f', scale) + np.clip(np.rint(a / scale), -127,127).astype('i1').tobytes()

def train(output):
    original = examples()
    data = augment(original)
    # Only clean words determine the vocabulary. A typo cannot create a new token ID.
    enc = CountVectorizer(analyzer=features, binary=True, dtype=np.float64).fit(original)
    matrix = unit(enc.transform(data))
    mlp = MLPClassifier((48,), activation='tanh', learning_rate_init=.009, random_state=SEED,
                        batch_size=128, max_iter=100, alpha=.002, tol=.00005).fit(matrix, list(data.values()))
    events = enc.get_feature_names_out().tolist()
    classes = mlp.classes_.tolist()
    header = struct.pack('<4sIHH', b'YNK1',len(events),len(classes),mlp.hidden_layer_sizes[0])
    tokens = b''.join(struct.pack('B',len(token)) + token.encode('ascii') for token in classes+events)
    blob = header + tokens
    for weights,bias in zip(mlp.coefs_, mlp.intercepts_):
        blob += quantize(weights) + bias.astype('<f4').tobytes()
    output.write_bytes(blob)
    print(f'{len(original)} original / {len(data)} augmented examples, {len(classes)} classes, '
          f'{len(events)} features, {mlp.n_iter_} epochs, {len(blob)} bytes')
    print(hashlib.sha256(blob).hexdigest())

if __name__ == '__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('--out',default=TARGET,type=Path)
    train(parser.parse_args().out)
