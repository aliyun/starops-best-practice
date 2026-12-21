"""models.py 单元测试：思考强度解析、校验与 payload 构建。"""

import json
import os

from starops_sdk_samples.client.models import (
    Model,
    ModelsConfig,
    Provider,
    ReasoningEffortConfig,
    build_config_with_model,
    build_model_json,
    find_config_path,
    get_model,
    load_models,
    validate_effort,
)


def _cfg():
    return ModelsConfig(
        providers=[
            Provider(
                provider="qwen",
                display_name="Qwen",
                models=[
                    Model(
                        model_id="qwen4-max",
                        display_name="Qwen 4-Max",
                        short_name="4-Max",
                        reasoning_effort=ReasoningEffortConfig(
                            default="high", options=["low", "high", "xhigh"]
                        ),
                    ),
                    Model(model_id="no-effort", display_name="No Effort"),
                ],
            )
        ]
    )


def test_build_model_json_without_effort():
    assert build_model_json("qwen", "qwen3.8-max") == '{"provider":"qwen","modelID":"qwen3.8-max"}'
    assert build_model_json("qwen", "qwen3.8-max", "") == '{"provider":"qwen","modelID":"qwen3.8-max"}'


def test_build_model_json_with_effort():
    result = build_model_json("qwen", "qwen3.8-max", "xhigh")
    assert json.loads(result) == {"provider": "qwen", "modelID": "qwen3.8-max", "reasoningEffort": "xhigh"}


def test_build_config_with_model_effort():
    result = build_config_with_model("qwen", "qwen3.8-max", "low")
    parsed = json.loads(result)
    assert parsed["model"]["reasoningEffort"] == "low"
    assert parsed["disableThreadData"] is False
    assert "reasoningEffort" not in json.loads(build_config_with_model("qwen", "qwen3.8-max"))["model"]


def test_get_model():
    cfg = _cfg()
    assert get_model(cfg, "qwen", "qwen4-max") is not None
    assert get_model(cfg, "qwen", "nonexistent") is None
    assert get_model(cfg, "unknown", "qwen4-max") is None


def test_validate_effort():
    cfg = _cfg()
    assert validate_effort(cfg, "qwen", "qwen4-max", "xhigh")
    assert not validate_effort(cfg, "qwen", "qwen4-max", "max")
    assert not validate_effort(cfg, "qwen", "no-effort", "high")
    assert not validate_effort(cfg, "qwen", "nonexistent", "high")


def test_load_models_parses_reasoning_effort(tmp_path):
    config_path = tmp_path / "models.json"
    config_path.write_text(
        json.dumps(
            {
                "providers": [
                    {
                        "provider": "qwen",
                        "displayName": "Qwen",
                        "models": [
                            {
                                "modelId": "qwen4-max",
                                "displayName": "Qwen 4-Max",
                                "shortName": "4-Max",
                                "reasoningEffort": {"default": "high", "options": ["low", "high", "xhigh"]},
                            }
                        ],
                    }
                ]
            }
        ),
        encoding="utf-8",
    )
    cfg = load_models(str(config_path))
    effort = cfg.providers[0].models[0].reasoning_effort
    assert effort is not None
    assert effort.default == "high"
    assert effort.options == ["low", "high", "xhigh"]


def test_real_config_has_effort_for_every_model():
    path = find_config_path()
    if not os.path.exists(path):
        import pytest

        pytest.skip("config/models.json not found")
    cfg = load_models(path)
    assert cfg.providers[0].provider == "qwen"
    assert cfg.providers[0].models[0].model_id == "qwen4-max"
    for p in cfg.providers:
        for m in p.models:
            assert m.reasoning_effort is not None, f"{p.provider}/{m.model_id} missing reasoningEffort"
            assert m.reasoning_effort.default in m.reasoning_effort.options
