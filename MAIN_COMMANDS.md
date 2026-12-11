# HealthMate: основные команды

## 1) Запуск инфраструктуры (Docker)

```powershell
docker compose up -d
```

Проверка Qdrant:

```powershell
Invoke-RestMethod -Method Get http://localhost:6333/collections
```

## 2) Установка Python-зависимостей (AI)

```powershell
cd ai
pip install -r requirements.txt
```

## 3) Запуск сервисов

AI (RAG):

```powershell
cd ai
uvicorn app.main:app --host 0.0.0.0 --port 8001 --reload
```

Backend (Spring):

```powershell
cd backend
mvn spring-boot:run
```

Frontend (Vue):

```powershell
cd frontend
npm install
npm run dev
```

## 4) Создание и пересоздание коллекции Qdrant (drugs)

Создать коллекцию:

```powershell
cd ai
python scripts/create_qdrant_collection.py
```

Пересоздать коллекцию:

```powershell
cd ai
python scripts/recreate_qdrant_collection.py
```

Опционально (с параметрами):

```powershell
cd ai
python scripts/recreate_qdrant_collection.py --collection drugs --size 1024 --distance Cosine --qdrant-url http://localhost:6333
```

## 5) Загрузка препаратов из VIDAL

Пример на 100 файлов:

```powershell
cd ai
python scripts/load_drugs_to_qdrant.py "D:\vidal_cd1823\vidal_2018-2023\data\docs" --limit 100
```

Полная загрузка:

```powershell
cd ai
python scripts/load_drugs_to_qdrant.py "D:\vidal_cd1823\vidal_2018-2023\data\docs"
```

## 6) Быстрая проверка количества записей

```powershell
$body = @{ exact = $true } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:6333/collections/drugs/points/count -ContentType "application/json" -Body $body
```
