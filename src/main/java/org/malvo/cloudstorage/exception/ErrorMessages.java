package org.malvo.cloudstorage.exception;

public class ErrorMessages {
    public final static String RESOURCE_NOT_FOUND = "Ресурс не найден";
    public final static String INVALID_OR_MISSING_PATH = "Невалидный или отсутствующий путь";
    public final static String USER_NOT_AUTHORIZED =  "Пользователь не авторизован";
    public final static String RESOURCE_TO_ALREADY_EXISTS = "Ресурс, лежащий по пути %s уже существует";
    public final static String FILE_ALREADY_EXISTS = "Файл уже существует";
    public final static String INVALID_REQUEST_BODY = "Невалидное тело запроса";
    public final static String INVALID_OR_MISSING_QUERY = "Невалидный или отсутствующий поисковый запрос";

    public final static String DIRECTORY_DOESNT_EXIST = "Папка не существует";
    public final static String PARENT_DIRECTORY_DOESNT_EXIST = "Родительская папка не существует";
    public final static String DIRECTORY_ALREADY_EXISTS = "Папка уже существует";
    public final static String INVALID_OR_MISSING_PATH_TO_NEW_DIRECTORY = "Невалидный или отсутствующий путь к новой папке";

    public final static String VALIDATION_EXCEPTION = "Ошибка валидации";
    public final static String USERNAME_CONSTRAINT_VIOLATION = "Имя пользователя должно быть от 8 до 32 символов";
    public final static String EMPTY_USERNAME_CONSTRAINT_VIOLATION = "Имя пользователя не должно быть пустым";
    public final static String PASSWORD_CONSTRAINT_VIOLATION = "Пароль должен быть от 8 до 72 символов";
    public final static String EMPTY_PASSWORD_CONSTRAINT_VIOLATION = "Пароль не должен быть пустым";
    public final static String USERNAME_ALREADY_EXISTS = "Username занят";
    public final static String USERNAME_OR_PASSWORD_IS_WRONG = "Неверные данные";
    public final static String USER_NOT_AUTHENTICATED = "Запрос исполняется неавторизованным юзером";

    public final static String UNKNOWN_EXCEPTION = "Неизвестная ошибка";
}
