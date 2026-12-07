package net.emirgroup.summary.controller;

import lombok.RequiredArgsConstructor;
import net.emirgroup.summary.model.Summary;
import net.emirgroup.summary.service.SummaryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
public class SummaryController {
    private final SummaryService service;

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String home() {
        return "<html><body><h1>Summary API</h1><a href=\"/users/1/summary\">User 1 summary</a></body></html>";
    }

    @GetMapping("/users/{id}/summary")
    public Summary getSummary(@PathVariable long id) {
        if (id < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User id must be positive");
        }
        return service.getSummary(id);
    }
}
