package org.malvo.cloudstorage.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.malvo.cloudstorage.util.DirectoryUtil;

import java.util.regex.Pattern;


public class DirectoryValidator implements ConstraintValidator<ValidDirectory, String> {
    private static final Pattern pattern = Pattern.compile("^(?:[^/\\\\:*\"<>|]|/(?!/))*$");
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) return false;
        if (value.isEmpty()) return false;
        return DirectoryUtil.isDirectory(value)
                && pattern.matcher(value).matches();
    }
}
