package org.malvo.cloudstorage.util;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.UtilityClass;

@UtilityClass
public class DirectoryUtil {

    public boolean isDirectory(String path){
        return path.endsWith("/");
    }
    public boolean isNotDirectory(String path){
        return !isDirectory(path);
    }


    public ParsedPath parsedPath(String path){

        int index = isDirectory(path) ? path.substring(0,path.length()-1).lastIndexOf("/") : path.lastIndexOf("/");
        return new ParsedPath(
                path.substring(0, index + 1),
                path.substring(index + 1)
        );
    }

    @AllArgsConstructor
    @Getter
    public class ParsedPath{
        String path;
        String fileName;
    }
}
