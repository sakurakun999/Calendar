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
- **ビルドシステム**: Gradle 9.8.2 / Android Gradle Plugin 9.5.1 / KSP 2.3.14
- **Android SDK**: compileSdk 36 / targetSdk 36 / minSdk 26
- **UI / アーキテクチャ**: Android ViewBinding、ConstraintLayout、SwipeRefreshLayout、Fossify Commons 7.1.3
- **永続化 / バックグラウンド**: Room 2.8.5、WorkManager 2.12.0
- **品質管理**: Detekt 1.23.8、Android Lint、JUnit 4
- **CI / CD**: GitHub Actions（`.github/workflows/build-apk.yml` で `assembleFossDebug` を自動ビルドし APK をアーティファクト出力）

## 4. 環境構成・起動コマンド
- **ビルド（GitHub Actions）**:
  - `main` ブランチへのプッシュ、または GitHub Actions 画面からの手動実行（`workflow_dispatch`）で `Build Debug APK` ワークフローを実行する。
  - 生成された APK は GitHub Releases（`latest-debug` タグの `Fossify-Calendar-debug.apk`）へ自動上書き公開され、スマホのブラウザから直接ダウンロード・インストールできる。Actions の Artifacts にも保存される。
- **ビルド（ローカル実行する場合）**:
  - JDK 17 と Android SDK を準備し、`.\gradlew.bat assembleFossDebug` を実行する。
- **リリース署名**:
  - ローカルでは `keystore.properties`、CI では環境変数（`SIGNING_KEY_ALIAS` 等）で設定可能。

## 5. 変更履歴（Changelog）
- 2026-12-04: [UI改善] 月表示（`MonthView`）の予定バーを刷新（太字・上下左右中央揃え・余白拡充・長文クリップ・時間指定予定の淡色スタイル）、週の薄い水平区切り線・今日セルの背景ハイライト・土日（赤/青）の色分けを追加。
- 2026-12-04: [初期構築] プライベートリポジトリ管理の開始、`PROJECT_OVERVIEW.md` 作成、GitHub Actions による Debug APK 自動ビルドワークフロー（`.github/workflows/build-apk.yml`）を追加。
