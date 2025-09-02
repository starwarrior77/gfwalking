# WalkingMate

소개:
산책메이트를 구하기 위한 소셜 어플리케이션.

사용 툴:
데이터베이스로는 파이어베이스를 사용
어플리케이션 제작은 안드로이드 스튜디오-java로 제작

어플 사용 제한
:안드로이드 OS 버전 12(API 31) 이상인 경우에 사용가능.

## 🔐 보안 설정 가이드

### ⚠️ 중요: API 키 및 민감한 정보 설정

이 프로젝트는 보안을 위해 API 키와 민감한 정보를 환경 변수나 설정 파일로 관리합니다.

#### 1. Firebase 설정
1. `app/google-services.json.template` 파일을 복사하여 `app/google-services.json`으로 저장
2. Firebase 콘솔에서 프로젝트 설정 > 일반 > 내 앱 > Android 앱에서 `google-services.json` 다운로드
3. 다운로드한 파일을 `app/google-services.json`으로 저장

#### 2. API 키 설정
1. `app/src/main/res/values/secrets.xml` 파일을 복사하여 실제 API 키 값으로 채우기
2. 또는 `app/build.gradle`의 `buildConfigField` 값을 실제 API 키로 변경

#### 3. 필요한 API 키들
- **OpenWeatherMap API 키**: 날씨 정보 제공
- **Naver OAuth 클라이언트 정보**: 네이버 로그인
- **Naver Maps API 클라이언트 ID**: 지도 서비스
- **내부 서버 URL**: 음악 추천 서비스

#### 4. 보안 주의사항
- `google-services.json` 파일은 절대 Git에 커밋하지 마세요
- 실제 API 키는 공개 저장소에 올리지 마세요
- 팀원들과 공유할 때는 템플릿 파일만 공유하세요

### 🚀 빌드 및 실행
1. Android Studio에서 프로젝트 열기
2. Gradle 동기화 실행
3. 앱 실행

### 📱 지원 환경
- **최소 SDK**: API 31 (Android 12)
- **타겟 SDK**: API 32
- **권장 OS**: Android 12 이상 

