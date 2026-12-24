"""Where the skins, models and layers of each set lie, for the pigment tools."""
import json
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ART = ROOT / "common/src/main/resources/assets/projectnublar"
TX, MODELS = ART / "textures/entity", ART / "geckolib/models/entity"
# Layers in drawing order, as the game stacks them, without eyelids. A Triceratops shows one horn layer.
TRIKE_F = "base belly osteoderms toes mouth nostrils eyes horn1".split()
TRIKE_M = "base midtone darkercolor pattern head brown spots toes mouth eyesockets nostrils eyes horn1_v2".split()
SKINS = {
    ("tyrannosaurus_rex", "", "male"): "base belly yellow back pattern feet mouth teeth eyes nostrils claws".split(),
    ("tyrannosaurus_rex", "", "female"): "base belly back pattern mouth teeth eyes nostrils claws".split(),
    ("gallimimus", "", "female"): "base body-darkness peach tail-darkness brown body-stripes belly tail-stripes claws mouth nostrils eyes".split(),
    ("gallimimus", "", "male"): "base speckle green tail pattern body-stripes belly mouth claws nostrils eyes".split(),
    ("gallimimus", "jw", "female"): "base darker-color belly stripes claws mouth nostrils eyes".split(),
    ("gallimimus", "jw", "male"): "base lighter-color head-light body-spots white leg-spots claws nostrils mouth eyes".split(),
    ("brachiosaurus", "", "female"): "base belly back eyes mouth nostrils toes".split(),
    ("brachiosaurus", "", "male"): "base belly back blue eyes mouth nostrils toes".split(),
    ("brachiosaurus", "sorna", "female"): "base red belly stripes eyes mouth nostrils toes".split(),
    ("brachiosaurus", "sorna", "male"): "base red belly stripes eyes mouth nostrils toes".split(),
    ("triceratops", "", "female"): TRIKE_F,
    ("triceratops", "", "male"): TRIKE_M,
    ("triceratops", "sorna", "female"): "base belly midtone darkgreen purple feet toes mouth snout eyesockets nostrils eyes horn1".split(),
    ("triceratops", "sorna", "male"): "base belly midtone darkgreen feet white osteoderms mouth nostrils toes eyes horn1".split(),
    ("velociraptor", "", "female"): "base belly back stripes head feet claws mouth nostrils eyes".split(),
    ("velociraptor", "", "male"): "base belly yellow stripes head feet claws mouth nostrils eyes".split(),
    ("velociraptor", "sorna", "female"): "base belly stripes eyesockets feet claws mouth nostrils eyes".split(),
    ("velociraptor", "sorna", "male"): "base belly red stripes blue eyesockets claws mouth nostrils eyes quills".split(),
    ("dilophosaurus", "", "female"): "base back belly pattern whiteoutline red mouth nostrils teeth eyes frills frillsgreen frillswhite frillsred claws".split(),
    ("dilophosaurus", "", "male"): "base back belly pattern red mouth nostrils teeth eyes frills frillsred claws".split(),
    ("dilophosaurus", "jptg", "female"): "base back belly pattern whiteoutline mouth nostrils teeth eyes frills frillsgreen frillsred claws".split(),
    ("dilophosaurus", "jptg", "male"): "base back belly pattern whiteoutline mouth nostrils teeth eyes frills frillsgreen frillsred claws".split(),
}
# Cut from the artist's JWD skin and approved (the lead, 2026-12-23). Task 27 copies it over the male's files in the mod.
DRAFTS = {("dilophosaurus", "", "male"): ROOT / "docs/mockups/skins/dilophosaurus-jp-male"}


def layer_file(species, texture_set, sex, layer):
    if (species, texture_set, sex) in DRAFTS:
        return DRAFTS[species, texture_set, sex] / f"{layer}.png"
    base = TX / species / texture_set if texture_set else TX / species
    own = base / sex / f"{layer}.png"
    return own if own.exists() else base / "shared" / f"{layer}.png"


def read(path):
    return np.array(Image.open(path).convert("RGBA"))


def layers_of(species, texture_set, sex):
    return {name: read(layer_file(species, texture_set, sex, name)) for name in SKINS[species, texture_set, sex]}


def model_file(species, texture_set, sex):
    if species == "tyrannosaurus_rex" and sex == "male":
        return MODELS / "tyrannosaurus_rex_male.geo.json"
    own = MODELS / f"{species}_{texture_set}.geo.json"
    return own if texture_set and own.exists() else MODELS / f"{species}.geo.json"


def parents_of(model):
    bones = json.loads(Path(model).read_text(encoding="utf8"))["minecraft:geometry"][0]["bones"]
    return {b["name"]: b.get("parent") for b in bones}


def stack(layers):
    image = Image.new("RGBA", (1024, 1024))
    for layer in layers.values():
        image.alpha_composite(Image.fromarray(layer))
    return np.asarray(image)
