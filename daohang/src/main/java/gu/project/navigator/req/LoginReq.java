package gu.project.navigator.req;

import jakarta.validation.constraints.NotBlank;

public record LoginReq(
        @NotBlank String login,
        @NotBlank String password
) {}