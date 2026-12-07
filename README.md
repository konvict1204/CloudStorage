<h1>Проект по созданию облачного хранилища:</h1>
<h2>В проекте используется:</h2>
<li>Spring Boot Web</li>
<li>Spring Secutiry</li>
<li>Spring Sessions для Redis</li>
<li>Spring Data для работы с пользователями</li>
<li>Spring Liquibase для миграции</li>
<li>Minio для хранения файлов</li>
<li>Testcontainers для тестов</li>

<h2>Деплой:</h2>
<h3>Необходимо скачать deploy.zip, который содержит:</h3>

<li>.env - содержит необходимые переменные, которые можно поменять для себя.</li>
<li>dockerfile - скачивает репозитории, запускает тесты и создает сборку.</li>
<li>docker-compose.yaml - собирает и запускает итоговый проект.</li>
<h3>и выполнить команду</h3>

```bash
docker compose up
```

