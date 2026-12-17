package kr.thkim.technote.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class IpController {

    @GetMapping("/myip")
    public String myIpPage(HttpServletRequest request, Model model) {
        String clientIp = extractClientIp(request);
        String ipType = isIpv6(clientIp) ? "IPv6" : "IPv4";
        String userAgent = request.getHeader("User-Agent");
        if (userAgent == null || userAgent.isBlank()) {
            userAgent = "-";
        }

        String cfCountry = request.getHeader("CF-IPCountry");
        String protocol = request.getHeader("X-Forwarded-Proto");
        if (protocol == null || protocol.isBlank()) {
            protocol = request.getScheme();
        }

        model.addAttribute("clientIp", clientIp);
        model.addAttribute("ipType", ipType);
        model.addAttribute("userAgent", userAgent);
        model.addAttribute("protocol", protocol.toUpperCase());
        model.addAttribute("cfCountry", (cfCountry == null || cfCountry.isBlank()) ? null : cfCountry);
        model.addAttribute("hasCfHeader", request.getHeader("CF-Connecting-IP") != null);
        return "ip/index";
    }

    @GetMapping(value = "/myip/raw", produces = "text/plain; charset=UTF-8")
    @ResponseBody
    public String myIpRaw(HttpServletRequest request) {
        return extractClientIp(request);
    }

    private String extractClientIp(HttpServletRequest request) {
        String cfIp = request.getHeader("CF-Connecting-IP");
        if (cfIp != null && !cfIp.isBlank()) {
            return cfIp.trim();
        }
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isBlank()) {
            return xRealIp.trim();
        }
        return request.getRemoteAddr();
    }

    private boolean isIpv6(String ip) {
        return ip != null && ip.contains(":");
    }
}
