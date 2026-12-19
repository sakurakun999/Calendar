# プロジェクト概要

## 1. プロダクト概要
- **目的**: Fossify Calendar（オープンソース Android カレンダーアプリ）をベースに、独自カスタマイズおよびビルド運用を行うプロジェクト。
- **ベースリポジトリ**: `FossifyOrg/Calendar`（`upstream` リモートとして保持）

## 2. コア仕様・主要機能
- 日・週・月・年・予定リスト表示によるスケジュール管理
- イベント・タスクの作成、編集、繰り返し設定、リマインダー通知
- CalDAV 同期、ICS ファイルのインポート / エクスポート
- ホーム画面ウィジェット対応
- `foss` / `gplay` の2つのプロダクトフレーバー構成（ビルド対象は主に `foss`）

## 3. 技術スタック
- **言語**: Kotlin 2.3.10（JVM Target 17）
- **ビルドシステム**: Gradle 9.9.4 / Android Gradle Plugin 9.5.3 / KSP 2.3.15
- **Android SDK**: compileSdk 36 / targetSdk 36 / minSdk 26
- **UI / アーキテクチャ**: Android ViewBinding、ConstraintLayout、SwipeRefreshLayout、Fossify Commons 7.1.3
- **永続化 / バックグラウンド**: Room 2.8.5、WorkManager 2.12.0
- **品質管理**: Detekt 1.23.8、Android Lint、JUnit 4
- **CI / CD**: GitHub Actions（`.github/workflows/build-apk.yml` で固定リリースキーによる署名付き `assembleFossRelease` を自動ビルドし、`apksigner verify` 検証後に GitHub Releases へ通常リリース公開）

## 4. 環境構成・起動コマンド
- **ビルド（GitHub Actions）**:
  - `main` ブランチへのプッシュ、または GitHub Actions 画面からの手動実行（`workflow_dispatch`）で `Build Release APK` ワークフローを実行する。
  - 生成された署名付き APK（`Fossify-Calendar-foss-release.apk`）は、GitHub Releases に `v<VERSION_NAME>-r<run_number>` タグの通常リリースとして公開され、Actions の Artifacts（`fossify-calendar-foss-release-apk`）にも保存される。
- **ビルド（ローカル実行する場合）**:
  - JDK 21 と Android SDK を準備する。
  - デバッグビルドは `.\gradlew.bat assembleFossDebug`、署名付きリリースビルドは `keystore.properties` 配置後に `.\gradlew.bat assembleFossRelease` を実行する。
- **リリース署名（固定キー運用）**:
  - CI では以下 4 つの GitHub Actions Secrets を必須とし、未設定時はビルド前に失敗させる。
    - `SIGNING_KEYSTORE_BASE64`: PKCS12 キーストアの Base64 文字列（ジョブ実行中のみ `${{ runner.temp }}/release.keystore` へ復号し、終了時に削除）
    - `SIGNING_STORE_PASSWORD`: キーストアパスワード
    - `SIGNING_KEY_ALIAS`: 鍵エイリアス
    - `SIGNING_KEY_PASSWORD`: 鍵パスワード
  - ローカルでは `keystore.properties_sample` を参考に `keystore.properties` を作成する（Git 管理外）。
  - 秘密鍵ファイル（`*.jks` / `*.keystore` / `*.p12`）はリポジトリ外（例: `%USERPROFILE%\.android\fossify-calendar-release.jks`）で保管し、バックアップを取る。紛失すると以後同じ署名で上書き更新できなくなる。
- **スマホ側の初回切り替えと通常アップデート**:
  - **初回のみ**: 既存の公式版 Fossify Calendar（`org.fossify.calendar`）が入っている場合は署名不一致で衝突するため、必要なら予定を ICS エクスポートしてからアンインストールし、GitHub Releases の最新 `Fossify-Calendar-foss-release.apk` をインストールする。旧 Debug 版（`org.fossify.calendar.debug`）は別アプリ扱いになるため、移行確認後にアンインストールする。
  - **2 回目以降**: 同一固定キーで署名されているため、GitHub Releases（`/releases/latest`）または Obtainium 等の更新管理アプリから、データを保持したまま上書きアップデートできる。

## 5. 変更履歴（Changelog）
- 2026-12-19: [上流追従・署名配布移行] `upstream/main`（15 コミット: 祝日データ更新、Gradle 9.9.4 / AGP 9.5.3 / KSP 2.3.15 / lint baseline 更新）をマージ。固定リリースキーによる `assembleFossRelease`・`apksigner verify` 署名検証・`v<VERSION_NAME>-r<run_number>` 形式の GitHub Releases 通常公開へ移行し、`.gitignore` に `*.jks` / `*.keystore` / `*.p12` を追加。
- 2026-12-04: [UI改善] 月表示（`MonthView`）の予定バーを刷新（太字・上下左右中央揃え・余白拡充・長文クリップ・時間指定予定の淡色スタイル）、週の薄い水平区切り線・今日セルの背景ハイライト・土日（赤/青）の色分けを追加。
- 2026-12-04: [初期構築] プライベートリポジトリ管理の開始、`PROJECT_OVERVIEW.md` 作成、GitHub Actions による Debug APK 自動ビルドワークフロー（`.github/workflows/build-apk.yml`）を追加。
