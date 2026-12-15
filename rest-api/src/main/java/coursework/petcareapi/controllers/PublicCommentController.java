package coursework.petcareapi.controllers;

import coursework.petcareapi.repositories.*;
import coursework.petcareapi.security.ApiAuth;
import coursework.petcaresystem.model.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/companies/{companyId}/comments", "/api/providers/{providerId}/comments"})
public class PublicCommentController {
    private final PublicCommentRepository comments;
    private final CompanyRepository companies;
    private final EmployeeRepository employees;
    private final IdAllocator ids;
    private final ApiAuth auth;

    public PublicCommentController(PublicCommentRepository comments, CompanyRepository companies,
                                   EmployeeRepository employees, IdAllocator ids, ApiAuth auth) {
        this.employees = employees;
        this.comments = comments; this.companies = companies; this.ids = ids; this.auth = auth;
    }

    record CommentInput(String body, Integer parentId) {}
    record CommentResponse(int id, Integer companyId, Integer providerId, int authorId, String authorName, Integer parentId,
                           String body, LocalDateTime createdAt, LocalDateTime editedAt, boolean deleted) {
        static CommentResponse from(PublicComment c) {
            User a = c.getAuthor();
            String aName = a == null ? "" : (a.getFirstName() + " " + a.getLastName()).trim();
            if (aName.isEmpty() && a != null) aName = a.getUsername();
            return new CommentResponse(c.getId(), c.getCompany() == null ? null : c.getCompany().getId(),
                    c.getProvider() == null ? null : c.getProvider().getId(), a.getId(), aName,
                    c.getParent() == null ? null : c.getParent().getId(),
                    c.isDeleted() ? "[removed]" : c.getBody(), c.getCreatedAt(), c.getEditedAt(), c.isDeleted());
        }
    }

    @GetMapping
    public List<CommentResponse> list(@PathVariable Map<String, String> path) {
        CommentProfile profile = profile(path);
        var thread = profile instanceof Company ? comments.findByCompany_IdOrderByCreatedAtAscIdAsc(profile.profileId())
                : comments.findByProvider_IdOrderByCreatedAtAscIdAsc(profile.profileId());
        return thread.stream().map(CommentResponse::from).toList();
    }

    @PostMapping
    @Transactional
    public ResponseEntity<CommentResponse> create(@PathVariable Map<String, String> path, @RequestBody CommentInput input) {
        CommentProfile profile = profile(path); validate(input);
        PublicComment parent = null;
        if (input.parentId() != null) {
            parent = comment(profile, input.parentId());
            if (parent.isDeleted()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot reply to removed comment.");
        }
        PublicComment saved = comments.saveAndFlush(new PublicComment(ids.next("PublicComment"), profile,
                auth.user(), parent, input.body().trim()));
        return ResponseEntity.created(URI.create("/api/" + (profile instanceof Company ? "companies/" : "providers/")
                        + profile.profileId() + "/comments/" + saved.getId()))
                .body(CommentResponse.from(saved));
    }

    @PutMapping("/{id}")
    @Transactional
    public CommentResponse edit(@PathVariable Map<String, String> path, @PathVariable int id, @RequestBody CommentInput input) {
        PublicComment comment = comment(profile(path), id); validate(input);
        if (!comment.getAuthor().sameUser(auth.user()) && !auth.admin())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only author can edit comment.");
        if (comment.isDeleted()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Comment was removed.");
        comment.setBody(input.body().trim());
        return CommentResponse.from(comments.saveAndFlush(comment));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Map<String, String> path, @PathVariable int id) {
        auth.adminOnly();
        PublicComment comment = comment(profile(path), id);
        comment.setDeleted(true); comments.saveAndFlush(comment);
        return ResponseEntity.noContent().build();
    }

    private void validate(CommentInput input) {
        if (input == null || input.body() == null || input.body().isBlank() || input.body().length() > 4000)
            throw new IllegalArgumentException("Comment must contain 1–4000 characters.");
    }
    private CommentProfile profile(Map<String, String> path) {
        if (path.containsKey("providerId")) {
            int id = Integer.parseInt(path.get("providerId"));
            return employees.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Caregiver not found."));
        }
        int id = Integer.parseInt(path.get("companyId"));
        return companies.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Company not found."));
    }
    private PublicComment comment(CommentProfile profile, int id) {
        PublicComment comment = comments.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!comment.belongsTo(profile)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return comment;
    }
}
