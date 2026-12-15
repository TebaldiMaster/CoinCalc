🌐 [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | **日本語**

# 変更履歴 (Changelog)

## [0.4.3.1] - 2026-12-15

### 追加・改善
- **アプリ情報 (Sobre) に公式サイトと動的「その他のプラットフォーム」メニューを追加 (GTK 4・Flutter・Android Kotlin):** GitHub の上に **公式サイト** リンクを追加し、`Mobile` 項目を現在のOS以外のプラットフォーム (`Linux`・`Android`・`iOS`・`macOS`・`Windows`) のみを動的に表示して公式サイトへ誘導する折りたたみメニューに置き換えました。
- **GTK 4 アプリ情報ウィンドウの余白と動的リサイズ調整:** 下部余白を広げ、折りたたみメニューの開閉に合わせてウィンドウの高さが自動で拡大・縮小するようにしました。

## [0.4.3] - 2026-12-15

### 追加
- **全プラットフォーム統一アイコン:** デスクトップ版アイコン ([`assets/coincalc.svg`](../assets/coincalc.svg)) を **Android Kotlin**・**Flutter** (iOS/macOS/Windows)・**Windows GTK 4** に適用しました。
- **Android Kotlin 機能パリティ & Glassmorphism テーマ:** Semifusa Android Player 風の **Glass** ダークテーマを標準採用し、設定タブ分割（一般・外観・ヘルプ）、**高度モード + 対話式 `Canvas` グラフ**、主要28法定通貨・13暗号資産・検索・オフラインキャッシュ・全プロバイダを実装しました。
- **モバイル入力切替 & 通貨ボタン枠線:** 外観設定にモバイル専用オプション（システムキーボードを抑止し選択欄の下に展開する**内蔵電卓〔既定〕** vs **記号付きテンキー**）を追加し、通貨選択ボタンに視認性の高い枠線を付与しました。
- **`通貨コード — 名称` 表示・背景色・アップデート案内:** 既定表示を **コード — 名称** に変更、背景色カスタマイズ、起動時アップデートポップアップ、1文要約＋変更点表示、自動更新失敗時のリカバリ、Android 権限ガイド・iOS 手順ポップアップを追加しました。

### 変更・セキュリティ
- **`+` ボタンの法定通貨限定:** 暗号資産を自動追加せず、計算不可の通貨は計算可能な法定通貨へ自動切替します。
- **OWASP セキュリティ強化 & CI 改善:** `0o600` プライベートログ、`#RRGGBB` 厳格検証、AST・指数制限、HTTPS 強制＋2MB 上限、CRLF 無害化、Android R8/`allowBackup=false`/`usesCleartextTraffic=false`、Flutter 履歴補完および GitHub Release 再試行を導入しました。

## [0.4.2] - 2026-12-14

### 修正
- **暗号資産の推移グラフ (CoinGecko・Binance・Kraken・Yahoo Crypto):** 法定通貨 → 暗号資産ペアの自動反転に対応、**Kraken** の OHLC 履歴を実装、**Yahoo Crypto** の非USDペアを修正、履歴取得の自動フォールバックを追加。
- **期間メニューの一貫性と重複ペア時の自動シンプル復帰 (`chart.py`, `window.py`, Flutter):** 選択中ソースの対応期間のみを一貫して有効/グレー表示し、詳細モードで暗号資産→法定通貨への切替時に同一通貨 (`USD/USD`) になった場合はエラーを出さず自動でシンプルモードへ縮小します。
- **エラー表示の明確化 (`CC-HIST-002`)・メモリ/ウィンドウ修正・Wise・`1時間`/`24時間`期間:** 暗号資産選択時に詳細→シンプル切替で発生する GTK 4 レイアウトループを解消し、少額入力時の **Wise** 自動フォールバック誤作動を修正、**税・手数料の控除額と割合 (%)** の説明表示を復元、**1時間 (`hour`)** 期間追加・**1日 (24h)** の直近24時間表示修正・Xvfb スクリーンショット検証 (`coincalc-verify` + 内部チェックリスト) を追加しました。

## [0.4.1] - 2026-12-14

### 追加
- **Android ネイティブ版 (Kotlin + Jetpack Compose / Material You) (`android_kotlin/`):** ダイナミックカラー、統合取得元ピル、2〜4通貨、単位スケール、電卓、エラー報告に対応。
- **取得元の自動切り替え (`auto_fallback_source`):** 標準で有効。非対応通貨がある場合に対応取得元へ自動切替（**一般**から無効化可能）。
- **アプリ内 Changelog ビューアと統合ヘルプメニュー (`設定 → ヘルプ`):** 全6言語で **Changelog** 閲覧に対応し、**アプリについて** をクリック可能にして全項目を1つのリストに統合（Linux GTK 4・Flutter・Android Kotlin）。
- **自動確認と自動更新の分離:** **アップデートを自動確認** と **自動更新** を分離（自動確認オフ時は自動更新を無効化）。
- **直感的な取得元ピル:** `[法定通貨 | 暗号資産]` スイッチと取得元メニューを1つのピルに統合。

### 修正
- **通貨切り替え時の不具合 (法定通貨 ↔ 暗号資産):** 古いスケールをクリアし即時再計算、計算不可時はエラーダイアログ (`CC-SRC-003` / `CC-NET-001`) を表示。

## [0.4.0] - 2026-12-14

### 追加
- **13種類の暗号資産・ステーブルコイン:** `BTC`, `ETH`, `SOL`, `BNB`, `XRP`, `ADA`, `LTC`, `LINK`, `USDT`, `USDC`, `DAI`, `EURC` + **Pearl (`PEARL`)**。**CoinGecko**・**Binance**・**Kraken**・**Yahoo Finance (Crypto)** が法定通貨ソースと同時稼働。
- **単位スケール切替:** `BTC / mBTC / sat`, `ETH / mETH / Gwei`, `SOL / mSOL / lamport`, `LTC / mLTC / litoshi`。
- **ズームと動的スケーリング:** `Ctrl + Scroll`、`Ctrl+0`、**外観**での倍率指定、ウィンドウサイズに応じた自動拡大縮小、数式結果フォントの拡大。

## [0.3.1] - 2026-12-14

### 追加
- **Banco Central do Brasil (PTAX)** と **Bank of Canada** を追加。**Tebaldi** に GitHub リンクと公開予定リンク欄を追加。

### 修正
- **Wise「手数料・税込み」:** 常に1番目の通貨ブロックを基準として保持。

## [0.3.0] - 2026-12-14

### 追加
- **Flutter マルチプラットフォーム版 (`flutter_app/`):** **Android**・**iOS**・**Windows** 対応の Material 3 アプリ（2〜4通貨、6取得元、電卓、`fl_chart` グラフ、6言語、エラー報告）。
- **MITライセンス・プライバシー・多言語ドキュメント:** 全バージョンの **ヘルプ → ライセンス** に `LICENSE` 表示を追加、6言語の README/Changelog とプライバシー説明を追加。
- **GitHub Actions:** `build-windows.yml` および `build-flutter.yml` (Android APK・Windows・iOS)。

## [0.2.0] - 2026-12-14

### 追加
- **エラー報告・診断機能:** 構造化エラーコード (`CC-NET-001` 等)、任意の返信用メールアドレス欄付き **エラーを報告** ダイアログ、セッションログを含む `mailto:36236888+TebaldiMaster@users.noreply.github.com` 自動作成。
- **セッションログ・永続ログ:** 一時ログ (`/tmp/coincalc-session.log`) および **設定 → 一般** の **終了後もログを保存する** (`persist_logs`、標準オフ)。
- **ヘルプのフィードバックと更新:** **フィードバックを送信** フォーム、**アップデートを確認** ボタン (GitHub/APT/Flathub対応準備済み)、**自動更新** スイッチ。
- **翻訳とテスト:** 6言語の完全翻訳および単体テスト。

## [0.1.0] - 2026-12-14

### 追加
- **GTK 4 + Libadwaita** ネイティブUI、オフラインキャッシュ、2〜4通貨同時比較 (`+`, `×`, `⇄`)、双方向編集、通貨検索。
- レート取得元: **Wise** (手数料・税込み対応)、**Yahoo Finance**、**AwesomeAPI**、**Frankfurter (ECB)**、**Banco Central (PTAX)**、**Open ExchangeRate-API**。
- 数式電卓 (`Ctrl+T`)、シンプル/詳細モード (`Ctrl+M`) と **Cairo** チャート、小数点2〜10桁、テーマ・色カスタマイズ、6言語対応、`.desktop` ランチャー。
