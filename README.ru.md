<div align="center">

[English](README.md) · [فارسی](README.fa.md) · [中文](README.zh.md) · [Русский](README.ru.md)

<img src="docs/brand/vesper.svg" width="120" alt="Vesper VPS logo" />

# Vesper VPS

**Нативный менеджер SSH и VPS для Android — флот серверов, терминал, SFTP, туннели и зашифрованное хранилище учётных данных, без аккаунта и облака.**

[![Latest release](https://img.shields.io/github/v/release/frank-vpl/Vesper-VPS?style=for-the-badge&label=Latest%20release&color=101719)](https://github.com/frank-vpl/Vesper-VPS/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/frank-vpl/Vesper-VPS/total?style=for-the-badge&label=Downloads&color=73E2BE)](https://github.com/frank-vpl/Vesper-VPS/releases)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3ddc84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/frank-vpl/Vesper-VPS/releases/latest)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge)](LICENSE)

[![Stars](https://img.shields.io/github/stars/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/stargazers)
[![Forks](https://img.shields.io/github/forks/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/forks)
[![Issues](https://img.shields.io/github/issues/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/issues)
[![Last commit](https://img.shields.io/github/last-commit/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/commits)

[Download](https://github.com/frank-vpl/Vesper-VPS/releases/latest) · [Getting started](docs/Getting-Started.md) · [Documentation](docs/README.md) · [Changelog](CHANGELOG.md) · [Discussions](https://github.com/frank-vpl/Vesper-VPS/discussions)

</div>

---

## Главное

- **Флот прежде всего** — хосты с поиском, избранным, группами, заметками, значками ОС и быстрым разбором SSH-адреса
- **Настоящие SSH-сессии** — несколько сессий, вход по паролю и ключу, строгая проверка ключа хоста с подтверждением отпечатка при первом подключении
- **Терминал + SFTP** — PTY-терминал со специальными клавишами и сниппетами, а также просмотр, загрузка и скачивание по SFTP
- **Зашифрованное хранилище** — учётные данные с шифрованием на устройстве, генерация RSA-3072 и зашифрованные резервные копии с парольной фразой
- **Без аккаунта, рекламы, аналитики и облака** — серверы и секреты остаются на вашем устройстве
- **8 языков** — английский, персидский и арабский с RTL, упрощённый китайский, русский, турецкий, немецкий и французский

- **Новое в 0.5.0** — выделение текста терминала долгим нажатием с настраиваемыми маркерами, прокруткой у краёв и плавающей панелью; мягкие переносы копируются как одна команда. Режим Read скрывает ввод, блокирует запись в терминал и даёт поиск, «Выбрать всё» и переходы вверх/вниз; карандаш возвращает Edit. Metrics одним запросом показывает выпуск Linux, ядро, архитектуру, аптайм, топологию и активность CPU, нагрузку, доступную память, swap, корневой диск и сетевые счётчики.
- **Новое в 0.4.0** — возобновление сессии из Fleet в одно касание, групповые фильтры хостов, поиск и быстрое подключение; компактный поиск сниппетов в Toolkit и под терминалом с Insert/Run; автодополнение команд из истории этого сервера у курсора (Settings → Terminal, включено по умолчанию); обычный выход из shell (`exit`, `logout` или Ctrl+D) закрывает сессию, даже если статус SSH приходит после EOF, а потерянное соединение может повторить попытку; About содержит Hossein Pira и ссылки на Telegram, почту и GitHub.
- **Новое в 0.3.0** — полноэкранный терминал с прямым вводом, переключателем сессий, двумя раскладками дополнительной клавиатуры, поиском по выводу, проверкой вставки и масштабом щипком; ограниченный VT-экран с ANSI-цветами, альтернативным экраном, прикладными клавишами курсора и изменением размера. Обновлены Fleet, Toolkit с поиском, хлебные крошки и поиск папок в SFTP, живое превью оформления и все восемь языков.
- **Новое в 0.2.0** — 43 темы терминала с живым предпросмотром, полная дополнительная клавиатура (F1–F12, липкие Ctrl/Alt/Shift и символы), редактируемые сниппеты с вставкой/запуском, сохранённые пароли хостов в зашифрованном хранилище с именем пользователя `root` по умолчанию, а также прогресс загрузки/скачивания SFTP с процентами, размерами, скоростью, оставшимся временем и отменой; долгое нажатие на удалённый файл или папку открывает копирование, перемещение и удаление

## Скриншоты

<div align="center">

<img src="docs/screenshots/fleet-dark.jpg" width="19%" alt="Список серверов в тёмной теме" />
<img src="docs/screenshots/terminal.jpg" width="19%" alt="Терминал с neofetch" />
<img src="docs/screenshots/keyboard.jpg" width="19%" alt="Дополнительная клавиатура с F1-F12" />
<img src="docs/screenshots/metrics.jpg" width="19%" alt="Метрики сервера" />
<img src="docs/screenshots/files.jpg" width="19%" alt="Файловый браузер SFTP" />

<img src="docs/screenshots/sessions-dark.jpg" width="19%" alt="Инструменты сессии в тёмной теме" />
<img src="docs/screenshots/themes.jpg" width="19%" alt="Выбор темы терминала" />
<img src="docs/screenshots/terminal-light.jpg" width="19%" alt="Терминал в светлой теме" />
<img src="docs/screenshots/terminal-dracula.jpg" width="19%" alt="Терминал в теме Dracula" />
<img src="docs/screenshots/snippets.jpg" width="19%" alt="Сниппеты в Toolkit" />

<img src="docs/screenshots/credentials.jpg" width="19%" alt="Зашифрованные учётные данные" />
<img src="docs/screenshots/settings.jpg" width="19%" alt="Безопасность, скрытие IP и резервная копия" />
<img src="docs/screenshots/fleet-light.jpg" width="19%" alt="Список серверов в светлой теме" />
<img src="docs/screenshots/sessions-light.jpg" width="19%" alt="Инструменты сессии в светлой теме" />

</div>

> Настоящие скриншоты Android-приложения. Адреса серверов и имена хостов размыты для конфиденциальности.

## Обзор

Vesper VPS — нативное приложение на Kotlin и Jetpack Compose для управления собственным флотом VPS с Android. Добавляйте хосты, подключайтесь по SSH, выполняйте команды в терминале, перемещайте файлы по SFTP, проверяйте состояние Linux-сервера по запросу и открывайте локальные TCP-пробросы — всё в одном интерфейсе Material 3 для компактных телефонов, планшетов и слабых устройств.

- **Новое в 0.2.0:** скрытие IP в списках включено по умолчанию (`*****.89`) с кнопкой-глазом; формы и подключение сохраняют настоящий адрес.

## Возможности

### Флот и подключение

- Создание, редактирование и удаление хостов с поиском, избранным, группами, сортировкой по недавним, заметками и 24 цветными значками ОС
- Быстрое подключение вставкой SSH-команды или URI
- Несколько SSH-сессий с входом по паролю или SSH-ключу
- Подтверждение SHA-256 отпечатка хоста при первом подключении и строгая проверка после; изменённый ключ блокируется и никогда не заменяется молча
- Явное переподключение и повторы с ограниченной экспоненциальной задержкой и джиттером

### Терминал, файлы и туннели

- PTY-терминал с потоковым выводом UTF-8, ограниченным скроллбэком, разбором ANSI, клавишами Ctrl/Tab/Esc, стрелками и функциональными клавишами, скрытым вводом и сниппетами, вставляемыми для проверки перед отправкой
- Просмотр каталогов SFTP, создание папок, загрузка и скачивание через Android Storage Access Framework — без широких разрешений на файлы
- Состояние Linux по запросу: uptime, корневая файловая система, память, ядро и нагрузка по SSH
- Локальный TCP-проброс SSH на 127.0.0.1, добавление и удаление во время подключения

### Хранилище, резервные копии и приватность

- Повторно используемые пароли и приватные ключи с шифрованием на устройстве, импорт файла ключа и генерация RSA-3072 с копируемым публичным ключом
- Защищённая парольной фразой аутентифицированная ZIP-копия и восстановление хостов, учётных данных, групп и сниппетов
- Управление известными хостами, опциональная защита от скриншотов и ограниченная история активности без логов команд
- Без аккаунта, рекламы, аналитики, встроенных вебвью и облачной зависимости; облачная копия ОС отключена

### Опыт использования

- Оригинальная мятно-петрольная идентичность Material 3, светлая, тёмная и системная темы
- Нижняя навигация на телефонах; навигационный рейл и двухпанельный флот на больших планшетах
- 8 языков интерфейса, включая персидский и арабский RTL; адреса и вывод терминала остаются LTR
- Уведомление foreground-сервиса для активных сессий, опциональный keepalive и режим низкого энергопотребления

## Скачать

Получите последний подписанный APK из [GitHub Releases](https://github.com/frank-vpl/Vesper-VPS/releases/latest). Vesper VPS требует Android 6.0 (API 23) или новее. Есть один универсальный APK для всех архитектур — в приложении нет нативных библиотек.

| Сборка | Для кого |
| --- | --- |
| **universal** | Все Android-устройства — единственная нужная сборка |

> Перед установкой проверьте загрузку по контрольной сумме SHA-256, публикуемой с каждым релизом.

## Начало работы

1. **Скачайте и установите** универсальный APK из [последнего релиза](https://github.com/frank-vpl/Vesper-VPS/releases/latest).
2. **Добавьте учётные данные** в Toolkit → Credentials или используйте временный пароль/ключ, затем добавьте хост во Fleet.
3. **Подключитесь и проверьте** — при первом подключении независимо сверьте показанный SHA-256 отпечаток хоста с вашим сервером или провайдером, прежде чем принимать его.

## Статус релиза

Версия 0.5.0 — текущий публичный релиз для разработчиков. Терминал — не полный эмулятор xterm, поэтому продвинутые curses/TUI-программы не гарантируются. Сначала тестируйте на некритичных серверах и сообщайте о проблемах с версией Android и моделью устройства.

## Сборка из исходников

Требования: JDK 17, Android SDK platform 37 и Build Tools 36.0.0.

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

CI собирает, тестирует, подписывает и публикует релизы через GitHub Actions — см. `.github/workflows/android.yml`.

## Технологии

- **Интерфейс** — Kotlin · Jetpack Compose · Material 3
- **SSH** — форк mwiede JSch · SFTP · локальный проброс портов
- **Хранение** — Android Keystore · зашифрованное хранилище AES-256-GCM
- **Сборка** — Gradle · GitHub Actions

## Разработчик

**Hossein Pira** — Telegram [@h3dev](https://t.me/h3dev) · GitHub [@frank-vpl](https://github.com/frank-vpl) · h3dev.pira@gmail.com

## Лицензия

Vesper VPS — свободное программное обеспечение под лицензией [GNU General Public License v3.0](LICENSE). Сторонние компоненты и их лицензии перечислены в [licenses/README.md](licenses/README.md). Изменения каждой версии — в [CHANGELOG.md](CHANGELOG.md).
