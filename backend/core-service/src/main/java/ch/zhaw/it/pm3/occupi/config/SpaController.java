package ch.zhaw.it.pm3.occupi.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Forwards all non-API routes to the React SPA's index.html so that
 * client-side routing (React Router) works when the user navigates directly
 * to a deep-link URL (e.g. /rooms, /dashboard).
 */
@Controller
public class SpaController {

    @GetMapping(value = {
            "/",
            "/{path:[^\\.]*}",
            "/admin/users",
            "/admin/maintenance",
            "/buildings/{buildingName}",
            "/buildings/{buildingName}/rooms/{roomName}"
    })
    public String forward() {
        return "forward:/index.html";
    }
}
