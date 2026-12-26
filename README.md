# mod-minecolonies-lmml-citizen

MineColonies の住民の見た目を、LittleMaid ModelLoader（LMML）のメイドに差し替えるクライアント寄りの NeoForge 1.21.1 mod（設計中）。
見た目と鳴き声だけを変え、ゲーム性には干渉しない。

## 方針
- 前例: [Colonies Maid Citizen](https://github.com/Wall-ev/Colonies-Maid-Citizen)（LGPL-2.1、Touhou Little Maid 用）。同じ構成で、描画先を LMML にする。
- `RenderBipedCitizen` への mixin で描画を乗っ取り、LMML の `MultiModelRenderer`（`LivingEntity & IHasMultiModel`）に渡す。
- `EntityCitizen` に mixin で `IHasMultiModel` を実装し、`MultiModelCompound` に委譲する。テクスチャ名と色は同期データに持つ。
- 住民の状態（座る・寝る・作業）と LMML の caps の対応は後回し。まず通常モデルのテクスチャ表示。

## 最初の目標
住民1人を LMML のメイドで表示する。

## 未決事項
- ライセンス（LMML は非営利のみ。Colonies Maid Citizen のコードを流用する場合は LGPL-2.1 に従う）
- LMML のソースは Yarn 名、MineColonies は Mojang 名。Architectury Loom + Yarn で依存を再マッピングする想定（未検証）

## ライセンス

この mod のコードは MIT ライセンスです（LICENSE を参照）。ただし、実行時に必要な MineColonies（GPLv3）、LittleMaidModelLoader（非営利のみ）、Mekanism などの mod には、それぞれのライセンスが別にあります。
