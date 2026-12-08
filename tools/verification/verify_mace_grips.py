import json
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/client/resources/assets/templar"
HAND_VIEWS = (
    "thirdperson_righthand",
    "thirdperson_lefthand",
    "firstperson_righthand",
    "firstperson_lefthand",
)


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"))


def referenced_models(definition):
    kind = definition.get("type")
    if kind == "minecraft:model":
        yield definition["model"]
    elif kind == "minecraft:composite":
        for component in definition.get("models", []):
            yield from referenced_models(component)
    elif kind == "minecraft:empty":
        return
    else:
        raise AssertionError(f"Unexpected mace model type: {kind!r}")


def main():
    rolling_pin = read_json(ASSETS / "models/item/mace/mace/rolling_pin.json")
    expected = {hand: rolling_pin["display"][hand] for hand in HAND_VIEWS}
    catalog = read_json(ASSETS / "maces/catalog.json")
    skin_ids = {entry["model"] for entry in catalog}

    assert not any("stormlander" in skin_id for skin_id in skin_ids)
    for removed_skin in ("stormlander", "stormlander_lightning"):
        assert not (ASSETS / "items/maces" / f"{removed_skin}.json").exists()

    bow_assets = ASSETS / "models/item/bow/bow"
    assert any(
        "templar:item/mace/mace/stormlander" in path.read_text(encoding="utf-8")
        for path in bow_assets.glob("eye_of_the_storm*.json")
    ), "The shared bow-cosmetic models must remain available."

    checked = set()
    for skin_id in skin_ids:
        if skin_id.endswith("_power_ring"):
            continue
        mapping = read_json(ASSETS / "items/maces" / f"{skin_id}.json")
        for model_id in referenced_models(mapping["model"]):
            assert model_id.startswith("templar:"), model_id
            model_path = ASSETS / "models" / f"{model_id.removeprefix('templar:')}.json"
            model = read_json(model_path)
            assert all(model.get("display", {}).get(hand) == transform for hand, transform in expected.items()), (
                f"Wrong held-item position: {model_path.relative_to(ROOT)}"
            )
            checked.add(model_id)

    assert len(checked) >= 90, f"Expected to verify all mace models; only checked {len(checked)}."
    print(f"PASS: Rolling Pin grip matches on all four views of {len(checked)} mace model components; Stormlander removed.")


if __name__ == "__main__":
    main()
