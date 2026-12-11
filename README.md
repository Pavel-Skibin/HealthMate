# HealthMate - AI Medical Assistant

Модульный монолит на Java Spring Boot для отслеживания приема лекарств с AI помощником на основе RAG системы.

## Технологический стек

### Backend

- **Java 21** + **Spring Boot 3.4.7**
- **Spring Security** (JWT + httpOnly cookies)
- **PostgreSQL** (основная БД)
- **Flyway** (миграции)
- **Jasypt** (AES-256 шифрование)

### Frontend

- **Vue.js 3**
- **Vite**

### AI & Search

- **Python FastAPI** (отдельный сервис)
- **Qdrant** (векторная БД для RAG)
- **sentence-transformers** + **BM25** (гибридный поиск)
- **DeepSeek API** (LLM)

---

## Быстрый старт

### 1. Запустить PostgreSQL и Qdrant

```bash
docker-compose up -d
```

Проверить готовность:

- PostgreSQL: `localhost:5432`
- Qdrant: `localhost:6333`

### 2. Запустить Backend

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

Backend запустится на `http://localhost:8080/healthmate`

### 3. Запустить Frontend (опционально)

```bash
cd frontend
npm install
npm run dev
```

Frontend запустится на `http://localhost:5173`

---

## Структура проекта

```
healthmate/
├── backend/                    # Java Spring Boot приложение
│   ├── src/main/java/com/healthmate/
│   │   ├── auth/              # Авторизация (регистрация, логин, JWT)
│   │   ├── profile/           # Медицинский профиль пользователя
│   │   ├── medications/       # Управление лекарствами и расписанием
│   │   ├── chat/              # Диалоги с AI
│   │   ├── aigateway/         # Прокси к Python сервису
│   │   ├── admin/             # Администрирование
│   │   ├── dashboard/         # Аналитика и сводка
│   │   ├── common/            # Общие утилиты (шифрование и т.д.)
│   │   ├── config/            # Конфигурация (Security, JWT и т.д.)
│   │   └── exception/         # Обработка ошибок
│   ├── src/main/resources/
│   │   ├── application.yml    # Конфигурация приложения
│   │   └── db/migration/      # Flyway миграции SQL
│   └── pom.xml                # Maven зависимости
│
├── frontend/                   # Vue.js 3 приложение
│   ├── src/
│   │   ├── components/        # Vue компоненты
│   │   ├── views/             # Страницы
│   │   ├── App.vue
│   │   └── main.js
│   └── package.json
│
├── docker-compose.yml         # Docker-compose для PostgreSQL + Qdrant
└── README.md
```

---

## Переменные окружения

Создайте файл `.env` в корне проекта (или используйте системные переменные):

### Для Backend

```env
# База данных
DB_URL=jdbc:postgresql://localhost:5432/HealthMate_DB
DB_USERNAME=healthmate_user
DB_PASSWORD=healthmate_user

# JWT
JWT_SECRET=your_very_long_secret_key_min_32_chars
JWT_EXPIRATION_MS=86400000

# Шифрование
AES_SECRET_KEY=your_aes_secret_key_base64_encoded

# Python сервис
PYTHON_SERVICE_URL=http://localhost:8001
PYTHON_INTERNAL_API_KEY=healthmate_internal_api_key

# Фронтенд
FRONTEND_URL=http://localhost:5173
```

### Для Python сервиса

```env
QDRANT_URL=http://localhost:6333
QDRANT_COLLECTION=drug_instructions
DEEPSEEK_API_KEY=your_deepseek_api_key
DEEPSEEK_API_URL=https://api.deepseek.com/v1/chat/completions
DEEPSEEK_MODEL=deepseek-chat
INTERNAL_API_KEY=healthmate_internal_api_key
MEDIA_DIR=/app/static/drugs
```

---

## API Endpoints

### Авторизация

- `POST /api/auth/register` - Регистрация
- `POST /api/auth/login` - Логин
- `POST /api/auth/logout` - Логаут
- `GET /api/auth/me` - Текущий пользователь

### Профиль

- `GET /api/profile` - Получить медпрофиль
- `PUT /api/profile` - Обновить медпрофиль

### Лекарства

- `GET /api/drugs/search?q=атровент` - Поиск лекарств
- `POST /api/medications` - Добавить препарат
- `GET /api/medications` - Список препаратов
- `DELETE /api/medications/{id}` - Soft delete
- `POST /api/medications/{id}/schedules` - Добавить расписание
- `GET /api/medications/{id}/intake-logs` - История приёмов
- `POST /api/medications/intake-logs/{logId}/take` - Отметить приём

### Диалоги с AI

- `GET /api/conversations` - Список диалогов
- `POST /api/conversations` - Создать диалог
- `GET /api/conversations/{id}/messages` - История сообщений
- `POST /api/conversations/{id}/messages` - Отправить сообщение
- `DELETE /api/conversations/{id}` - Удалить диалог

### Администрирование

- `GET /api/admin/drug-requests` - Очередь заявок на лекарства
- `POST /api/admin/drug-requests/{id}/approve` - Одобрить заявку
- `POST /api/admin/drug-requests/{id}/reject` - Отклонить заявку

### Сводка

- `GET /api/dashboard/summary?from=2024-03-01&to=2024-03-31` - Сводка режима приёма

---

## База данных

Все схемы и таблицы создаются автоматически через Flyway при запуске приложения.

**Основные таблицы:**

- `auth.users` - Пользователи
- `profile.medical_profiles` - Медкарточки (с шифрованием диагнозов и аллергий)
- `medications.drugs` - Справочник лекарств
- `medications.user_medications` - Личные препараты пользователя
- `medications.schedules` - Расписание приёма
- `medications.intake_logs` - История приёмов
- `chat.conversations` - Диалоги
- `chat.messages` - Сообщения
- `admin.drug_requests` - Заявки на добавление лекарств

---

## Безопасность

- **Авторизация:** stateless JWT в httpOnly cookie
- **Шифрование:** AES-256 для диагнозов и аллергий
- **CORS:** только с `FRONTEND_URL`
- **Internal API Key:** для защиты вызовов в Python сервис

---

## Примеры использования

### Регистрация

```bash
curl -X POST http://localhost:8080/healthmate/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "securepass123",
    "firstName": "Иван",
    "lastName": "Петров",
    "birthDate": "1990-03-15"
  }'
```

### Логин

```bash
curl -X POST http://localhost:8080/healthmate/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "user@example.com", "password": "securepass123"}'
```

### Получить текущего пользователя

```bash
curl -X GET http://localhost:8080/healthmate/api/auth/me \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

---

## Roadmap

- [ ] Полная реализация MedicationsService с логикой расписания
- [ ] Интеграция с Python AI сервисом
- [ ] Фронтенд UI
- [ ] Индексация лекарств в Qdrant
- [ ] Тесты

---

## Лицензия

MIT
