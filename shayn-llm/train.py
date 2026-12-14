import argparse
import json
from pathlib import Path

import torch

from model import ShaynLM

def load_config(path):
    return json.loads(Path(path).read_text(encoding="utf-8"))

def make_data(text, seq_len):
    ids = torch.tensor(list(text.encode("utf-8")), dtype=torch.long)
    if ids.numel() < seq_len + 1:
        ids = ids.repeat((seq_len + 1) // ids.numel() + 1)
    return ids

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--config", required=True)
    parser.add_argument("--data", default="data.txt")
    parser.add_argument("--out", default="checkpoints")
    args = parser.parse_args()

    cfg = load_config(args.config)
    device = "cuda" if torch.cuda.is_available() else "cpu"
    model = ShaynLM(
        cfg["vocab_size"], cfg["d_model"], cfg["n_layers"],
        cfg["n_heads"], cfg["max_seq_len"]
    ).to(device)

    print(f"device={device}")
    print(f"parameters={model.parameter_count():,}")

    ids = make_data(Path(args.data).read_text(encoding="utf-8"), cfg["max_seq_len"]).to(device)
    optimizer = torch.optim.AdamW(model.parameters(), lr=cfg["learning_rate"])
    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)

    for step in range(1, cfg["steps"] + 1):
        starts = torch.randint(
            0, ids.numel() - cfg["max_seq_len"] - 1,
            (cfg["batch_size"],), device=device
        )
        x = torch.stack([ids[s:s + cfg["max_seq_len"]] for s in starts])
        y = torch.stack([ids[s + 1:s + cfg["max_seq_len"] + 1] for s in starts])

        optimizer.zero_grad(set_to_none=True)
        _, loss = model(x, y)
        loss.backward()
        torch.nn.utils.clip_grad_norm_(model.parameters(), 1.0)
        optimizer.step()

        if step == 1 or step % 10 == 0:
            print(f"step={step} loss={loss.item():.4f}")

        if step % cfg["checkpoint_every"] == 0:
            torch.save({
                "step": step,
                "model": model.state_dict(),
                "config": cfg,
                "loss": float(loss.item())
            }, out / f"shayn-{step}.pt")

if __name__ == "__main__":
    main()
