package lt_web.controllers;

import jakarta.servlet.http.HttpServletRequest;
import lt_web.entity.User;
import lt_web.security.SecurityUtils;
import lt_web.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WaitingController {
    private final UserService userService;

    @Autowired
    public WaitingController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/waiting")
    public String waiting(HttpServletRequest req) {
        User u = SecurityUtils.resolveCurrentUser(req, userService);
        if (u != null) {
            req.setAttribute("username", u.getUserName());
            if (u.getRoleid() == 1) {
                return "redirect:/dashboard";
            } else if (u.getRoleid() == 2) {
                return "redirect:/admin/category/list";
            } else {
                return "redirect:/home";
            }
        }
        return "redirect:/login";
    }
}
