package lt_web.controllers;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lt_web.entity.User;
import lt_web.security.SecurityUtils;
import lt_web.services.RememberMeService;
import lt_web.services.UserService;
import lt_web.utils.Constant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginServlet {
    private final UserService userService;
    private final RememberMeService rememberMeService;

    @Autowired
    public LoginServlet(UserService userService, RememberMeService rememberMeService) {
        this.userService = userService;
        this.rememberMeService = rememberMeService;
    }

    @GetMapping("/login")
    public String showLogin(HttpServletRequest req, Model model) {
        User current = SecurityUtils.resolveCurrentUser(req, userService);
        if (current != null) {
            return "redirect:/waiting";
        }

        HttpSession session = req.getSession(false);
        if (session != null) {
            Object draft = session.getAttribute("loginDraftUsername");
            if (draft instanceof String draftName && !draftName.isBlank()) {
                model.addAttribute("rememberedUsername", draftName);
                session.removeAttribute("loginDraftUsername");
            }
            Object unactivated = session.getAttribute("unactivatedEmail");
            if (unactivated instanceof String email && !email.isBlank()) {
                model.addAttribute("unactivatedEmail", email);
                session.removeAttribute("unactivatedEmail");
            }
        }
        return Constant.View.LOGIN;
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return Constant.View.ACCESS_DENIED;
    }
}
