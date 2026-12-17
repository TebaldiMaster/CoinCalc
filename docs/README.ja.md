<div align="center">

🌐 [English](../README.md) | [Português (Brasil)](README.pt-BR.md) | [Español](README.es.md) | [Deutsch](README.de.md) | [Français](README.fr.md) | **日本語**

<sub>Changelog: [English](../CHANGELOG.md) | [Português (Brasil)](CHANGELOG.pt-BR.md) | [Español](CHANGELOG.es.md) | [Deutsch](CHANGELOG.de.md) | [Français](CHANGELOG.fr.md) | [日本語](CHANGELOG.ja.md)</sub>

# CoinCalc

**Linux向け GTK 4 & Libadwaita ネイティブ通貨計算・為替チャートアプリ**

[![バージョン](https://img.shields.io/badge/version-0.5.2.1-blue.svg)](CHANGELOG.ja.md)
[![ライセンス: MIT](https://img.shields.io/badge/License-MIT-green.svg)](../LICENSE)
[![Python](https://img.shields.io/badge/Python-3.10%2B-3776AB.svg)](https://www.python.org/)
[![GTK4](https://img.shields.io/badge/GTK-4-4A86CF.svg)](https://gtk.org/)
[![Libadwaita](https://img.shields.io/badge/Libadwaita-1.5%2B-3584E4.svg)](https://gnome.pages.gitlab.gnome.org/libadwaita/)

</div>

## CoinCalc 0.5.2.1

| プラットフォーム | 0.5.2.1 |
| --- | --- |
| Linux · GTK | 個人テスト中 |
| Android · Kotlin | 個人テスト中 |
| Windows · GTK + Flutter | 実験版 |
| macOS · Flutter | 実験版 |
| iOS · Flutter | 実験版 |

すべてのレート提供元で両替と支払いを同じ形のボタンで切り替えられます。両替時の費用控除は Wise のみです。請求通貨ごとにブランド、発行国、発行会社を選べます。 ヘルプからアプリ情報を開けます。小計の場合は費用の内訳を確認し、不明な手数料を入力してください。更新は安定版、実験版、または両方から選べます。

別の通貨の金額を編集すると元の価格が再計算されます。途中の通貨を削除してもグラフの色は変わりません。 モバイルのキーボードショートカット一覧はすぐに開きます。

[発行会社の調査は38通貨、62市場が対象です。手数料は商品により異なります。実験版のファイルはプラットフォームごとに分かれています。](issuers.md) · Android 0.4.4 (実験版) → 0.4.4.1 (安定版)

---

## 目的

**CoinCalc** は Zorin OS / GNOME 環境に自然に調和する高速・高精度な通貨換算アプリです。リアルタイム為替レート、**Wise** の手数料・税金シミュレーション、過去30年までの為替チャートを1つの軽量アプリで利用できます。

## ご注意 (Warnings)

> OS の仕様により実装不可能な制限事項は [`WARNINGS.md`](../WARNINGS.md) に記録しています:
- **Android (`.apk`):** Google Play 以外ではシステムの確認画面なしでのサイレント APK 更新が制限されます。初回更新時は不明なアプリのインストール許可画面へ案内し、`.apk` インストーラを直接起動します。
- **iOS (`.ipa` Sideload):** iOS サンドボックス制限により直接インストールできないため、`AltStore` / `SideStore` / `Sideloadly` のガイド（無料アカウントは7日ごとに再署名）を表示します。
- **macOS (`.dmg`)・Windows ポータブル (`.zip`):** サイレント置換の代わりに GitHub Releases を開きます。

## 主な機能

- **マルチ通貨比較 (2〜4列):** 最大4通貨を同時表示 (`+` / `×`)、双方向入力、隣接通貨の入れ替え (`⇄`)、前回通貨の自動記憶。
- **同時取得元 (法定通貨 + 暗号資産):** **CoinGecko**・**Binance**・**Kraken**・**Yahoo Finance (Crypto)**（主要12銘柄 + **Pearl (`PEARL`)**、単位スケール、自動切替）、**Bank of Canada**、**ズーム (`Ctrl + Scroll` / `Ctrl+0`)** 対応。
- **複数のレート取得元:** **Wise**（手数料・税込み切替対応）、**Yahoo Finance**、**AwesomeAPI**、**Frankfurter (ECB)**、**Banco Central do Brasil (PTAX)**、**Open ExchangeRate-API**。
- **電卓機能＆3種コピーボタン:** 入力欄での数式計算 (`150 + 45`, `200 * 1.15`, `%`)、デスクトップ入力欄内アイコン（**手動** / **自動**切替）、下部 **「閉じる ↑」** ボタン、**結果**・**`𝑓𝑥` 数式**・**概要＋取得元** の3種コピー（モバイルトースト付き）。
- **シンプル / チャートモード (`Ctrl+G`)・モーダルヘルプ (`?` / `Ctrl+H`):** **Cairo** 推移グラフ（**1h**〜**30年**・**カスタム**）、**自動カスケード＆取得元同期切替**、**カード内 10 色カラー選択**、最安・最高・変動率 (`%`)、ホバー表示。
- **カスタマイズ (`Ctrl+,` / `Ctrl+S`):** 小数点2〜10桁、**Glass**標準/システム/ライト/ダーク、全機種対応 **自由 RGB/HSV ピッカー**・**自動コントラスト維持 (`WCAG >= 4.2:1`)**、**デスクトップショートカット作成**、言語連動 **日付・時刻形式**、**`通貨コード — 名称`**、6言語履歴・更新ガイド対応。
- **診断とフィードバック:** 統一エラーカタログ [`ERRORS_GUIDE.md`](../ERRORS_GUIDE.md) (`CC-*`)、次回起動時クラッシュ確認、7日経過ログ自動削除、**Formspree** 直接送信＋**GitHub Issues** 対応。

## 使用技術

- **Python 3・GTK 4 & Libadwaita + Pango (`PyGObject`)・Cairo (`pycairo`)・CSS・SVG:** Linux ネイティブ版・デスクトップショートカット・Windows GTK 4 版 (`PyInstaller`)
- **Dart & Flutter (`flutter_app/`):** **Windows**・**iOS**・**macOS** 向け **Material You (Material 3)** ビルド（`fl_chart`・`http`・`shared_preferences`・`url_launcher`）
- **Kotlin & Jetpack Compose (`android_kotlin/`):** **Glassmorphism**・`Canvas` グラフ・物理ショートカット・`FileProvider`・R8/ProGuard 対応 Android ネイティブ版 (`Gradle`)
- **HTML5・CSS3・JavaScript (`site/`):** **Formspree REST API** 搭載 GitHub Pages 公式サイト
- **パッケージング & CI/CD:** `.deb`・`.flatpak`・**Inno Setup** (`.exe`)・`.ipa`・`.dmg` (`/Applications` シンボリックリンク)・SVG/PNG/ICO・**GitHub Actions**

## 互換性とシステム要件

| プラットフォーム | 対応 OS・バージョン | アーキテクチャ | 配布形式・実装・UI | 依存関係・セキュリティ | 必要容量・オフライン対応 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Linux** | Zorin OS 18+ / Ubuntu / Debian / Fedora / Arch (X11 / Wayland) | `x86_64` / `arm64` | `.deb`・`.flatpak`・`.tar.gz`・ソース (`coincalc/` — **GTK 4 + Libadwaita**・Cairo・統一アイコン) | `.flatpak`: GNOME Platform 47 同梱；`.deb`/ソース: Python 3.10+, GTK 4, Libadwaita 1.5+, PyGObject, `pycairo`・OWASP (`0o600`, AST/`#RRGGBB`) | 約25 MB・完全オフラインキャッシュ (`rates_cache.json`) |
| **Windows** | Windows 10 / 11 (64ビット) | `x86_64` | インストーラー (`-setup.exe`)・ポータブル (`.zip`)（**Zorin GTK 4** / **Material You Flutter `flutter_app/`**・統一アイコン） | 不要（GTK 4/Cairo または Flutter 同梱・管理者権限不要・OWASP HTTPS 保護） | 約30 MB (Flutter) 〜 約65 MB (GTK 4)・オフライン対応 |
| **Android** | Android 7.0 Nougat – Android 15 (API 24–35) | ARM64 / ARMv7 / x86_64 | 署名済み `.apk`（`android_kotlin/` — **Kotlin + Jetpack Compose Glassmorphism**・`Canvas` チャート・統一アイコン） | 不要（テレメトリー・Google Play サービス不要；最小権限；R8、`allowBackup=false`） | 約10 MB・ローカルオフラインキャッシュ |
| **iOS** | iOS 12+ (iPhone & iPad) | 64ビット (`arm64`) | 未署名 `.ipa` **サイドロード**（`flutter_app/` — **Flutter Material 3**・統一アイコン） | **AltStore**・**SideStore**・**Sideloadly**（無料 Apple ID は7日ごと再署名；`ITSAppUsesNonExemptEncryption = false`） | 約20 MB・ローカルオフラインキャッシュ |
| **macOS** | macOS (Apple Silicon & Intel) | `arm64` (M1–M4) & `x86_64` | アドホック署名 `.dmg`（`flutter_app/` — **Flutter Material 3**・統一アイコン） | 不要（Flutter 同梱・初回起動時は Gatekeeper 許可が必要） | 約45 MB・ローカルオフラインキャッシュ |

## 各プラットフォームのインストール方法

> バイナリ・インストーラーは [**公式サイト**](https://tebaldimaster.github.io/CoinCalc/#downloads) または [**GitHub Releases**](https://github.com/TebaldiMaster/CoinCalc/releases) からダウンロードできます。

### 1. Linux (`.deb` / `.flatpak` / `.tar.gz` / ソースコード)
- **Ubuntu / Zorin OS / Debian (`.deb`):** `sudo apt install ./CoinCalc-linux-all.deb`
- **Flatpak:** `CoinCalc-linux-x86_64.flatpak` を入手して `flatpak install ./CoinCalc-linux-x86_64.flatpak` を実行（**Flathub** 公式公開は `v0.6` で申請予定）。
- **ポータブル (`.tar.gz`):** `tar -xzf CoinCalc-linux-x86_64.tar.gz && python3 CoinCalc-linux/main.py`
- **ソースコードから実行:**
  1. **依存パッケージのインストール:**
     - Ubuntu/Debian/Zorin: `sudo apt install -y git python3 python3-gi python3-cairo gir1.2-gtk-4.0 gir1.2-adw-1`
     - Fedora: `sudo dnf install -y git python3 python3-gobject python3-cairo gtk4 libadwaita`
     - Arch: `sudo pacman -S --needed git python python-gobject python-cairo gtk4 libadwaita`
  2. **クローンして起動:**
     ```bash
     git clone https://github.com/TebaldiMaster/CoinCalc.git ~/.CoinCalc
     cd ~/.CoinCalc && python3 main.py
     ```

### 2. Windows (`-setup.exe` / ポータブル `.zip`)
1. **`CoinCalc-windows-x86_64-setup.exe`**（Zorin GTK 4）または **`CoinCalc-flutter-windows-setup.exe`**（Material You Flutter）、あるいは対応する `.zip` をダウンロードします。
2. インストーラーは管理者権限不要で実行でき、`.zip` 版は展開して `CoinCalc.exe` を起動します。SmartScreen が表示された場合は **詳細情報 → 実行** を選択してください。

### 3. Android (`.apk`)
1. **`CoinCalc-android-kotlin.apk`** を端末にダウンロードし、タップしてインストールします。
2. 初回のみ **設定** から「不明なアプリのインストール」を許可してください。

### 4. iOS (`CoinCalc-iOS-unsigned.ipa` サイドロード)
1. **`CoinCalc-iOS-unsigned.ipa`** を **AltStore**・**SideStore**・**Sideloadly** で Apple ID を用いて転送します。
2. **設定 → 一般 → VPNとデバイス管理** で開発元を信頼してください（無料アカウントは7日ごとの更新が必要です）。

### 5. macOS (`.dmg`)
1. **`CoinCalc-macOS.dmg`** を開き、**CoinCalc** を **アプリケーション** フォルダへドラッグします。
2. 初回起動時に Gatekeeper でブロックされた場合は、右クリック → **開く**、またはターミナルで `xattr -cr /Applications/coincalc.app` を実行してください。

## キーボードショートカット

| ショートカット | 動作 |
| :--- | :--- |
| `Ctrl+R` | レートを更新 |
| `Ctrl+G` | シンプル / チャートを切り替え |
| `Ctrl+H` | モーダルヘルプ（ショートカット）を開く / 閉じる |
| `Ctrl + Scroll` / `Ctrl+0` | ズーム (+ / - / 100%) |
| `Ctrl+,` / `Ctrl+S` | 設定を開く |

## フィードバック・不具合報告

ご意見やバグ報告は [GitHub Issues を作成](https://github.com/TebaldiMaster/CoinCalc/issues/new)（[一覧を見る](https://github.com/TebaldiMaster/CoinCalc/issues)）、[tebaldimaster.github.io/CoinCalc](https://tebaldimaster.github.io/CoinCalc/) の **Formspree** フォーム、またはアプリ内の **設定 → ヘルプ → フィードバックを送信** / **レポートを送信**（[`ERRORS_GUIDE.md`](../ERRORS_GUIDE.md)）からお送りください。

## プライバシーについて

**CoinCalc** はバックグラウンドでの自動テレメトリーや個人データの収集を一切行いません。
送信される**唯一**のデータは明示的な **フィードバック・エラー/クラッシュ報告**（`Formspree` POST または任意で **GitHub Issue**）のみであり、バックグラウンドでの自動送信は行いません。返信先や状況説明は任意で、ローカルログは既定で **7日後** に自動削除されます。

## Missing Features (プラットフォーム間の差異)

> [`MISSING_FEATURES.md`](../MISSING_FEATURES.md) で管理（OS 上の制約は [`WARNINGS.md`](../WARNINGS.md) を参照）：

不足している機能はありません。

## 今後の実装予定 (Roadmap)

> 以下は**計画中の機能**です（未実装）：
- **v0.6:** まず同時比較の上限を**最大10通貨**まで拡張し、続いて**グラフ左上の3モード切替スイッチ**（**複数ソースモード**〔2通貨固定・余分な列を自動で閉じ、同一/別時間帯の色分け重ね合わせ〕・**複数通貨モード**〔第1通貨基準で2〜10通貨を解放し、国旗の主要色から重複なしのデフォルト色を自動設定〕・**ヒゲ足 / Candlestick (OHLC) モード**〔同様に2通貨固定〕）、**iPad/タブレット**（左側に通貨・右側にグラフの50/50自動分割表示＋左右入替・無効化設定）および**折りたたみ端末展開時 (Android Fold・折りたたみ iPhone)** の自動分割グラフ表示、**Windows デザインプリセット**（**Windows 11**・**Windows 7 / Vista Frutiger Aero**）、さらに **Flathub への公式公開申請**（`com.tebaldi.CoinCalc`）を追加。
- **v0.7:** メインバー下中央に**為替モード ↔ ウルトラ計算機モード**切替スイッチを追加（初期3枠の通貨・暗号資産入力と演算子ボックスによる計算結果表示、さらに `BTC(1) + USD(20)` のような公式通貨コード関数を直接入力できる**「自由入力」**サブスイッチを搭載）し、あわせて既存の **`?` ヘルプ** 領域内に換算・チャート・取得元・電卓・カスタマイズを案内する**インタラクティブチュートリアル**を追加。
