# Shayn from-scratch training smoke result

Date: 2026-12-15

This run used the ShaynLM implementation in this directory with randomly initialized weights.

Configuration:
- vocab: 256 byte values
- d_model: 128
- layers: 4
- heads: 4
- context: 256
- batch: 4
- steps: 100
- optimizer: AdamW
- learning rate: 3e-4
- device: CPU
- parameters: 854,272

Observed training:
- step 1 loss: 88.0662
- step 100 loss: 1.4868
- elapsed: about 11 seconds

This is an actual from-scratch training smoke run. It is not a claim that the 1.62B target model has already been trained.

The large configuration currently defines approximately 1.62B parameters. Training that configuration to useful quality requires substantial accelerator compute and a large training corpus; it cannot truthfully be completed on the current CPU environment simply by waiting overnight.
