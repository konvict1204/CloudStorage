package org.malvo.cloudstorage.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class RedirectController {
    @GetMapping(value = {"/files/","/login","/registration"})
    public String forward(){
        return "/index.html";
    }
}
