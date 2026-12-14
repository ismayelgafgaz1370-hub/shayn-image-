# Shayn LLM

This directory contains an independent language-model implementation for Shayn.

The model is initialized from random weights and does not import pretrained Llama or Qwen weights. The goal is for the learned weights to belong to Shayn itself.

Components:
- Shayn Transformer language model
- Shayn-owned byte tokenizer path (UTF-8 bytes)
- causal self-attention
- MLP blocks
- checkpointing and training loop
- deterministic computation remains outside the neural language model

Two configurations are provided:
- config_small.json: real local/CI training smoke test
- config_1b.json: approximately billion-parameter architecture target

Important: defining a billion-parameter architecture is not the same as training it. Real billion-parameter pretraining requires a large corpus and substantial accelerator compute. PyTorch provides DDP/FSDP and related distributed mechanisms for scaling such training jobs.

The first objective here is to establish a genuine from-scratch Shayn training pipeline and verify it with an actual training run. No pretrained model weights are used.
