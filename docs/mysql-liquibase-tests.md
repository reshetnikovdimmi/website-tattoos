# MySQL-профиль Liquibase-тестов

Тесты миграций не запускаются на H2: changelog содержит MySQL-специфичные changeset'ы
(`TEXT character set`, `information_schema`, `ALTER TABLE ... DROP FOREIGN KEY`).

## Запуск

Нужна **отдельная пустая MySQL-база**. Не используйте рабочую базу: Liquibase применит
все changeset'ы и создаст таблицы.

```bash
export TEST_MYSQL_URL='jdbc:mysql://127.0.0.1:3306/maxsim_liquibase_test?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
export TEST_MYSQL_USERNAME='maxsim'
export TEST_MYSQL_PASSWORD='secret'
./mvnw -Dtest=LiquibaseMigrationTest test
```

Без `TEST_MYSQL_URL` тесты автоматически пропускаются (`@EnabledIfEnvironmentVariable`).

Профиль: `src/test/resources/application-mysql-test.properties`.

## CI

Для CI можно поднять MySQL service и передать эти три переменные в job.
Для локального Docker:

```bash
docker run --rm -d --name maxsim-mysql-test \
  -e MYSQL_DATABASE=maxsim_liquibase_test \
  -e MYSQL_USER=maxsim \
  -e MYSQL_PASSWORD=secret \
  -e MYSQL_ROOT_PASSWORD=root \
  -p 3307:3306 mysql:8.0
```

После прогона контейнер нужно удалить.
