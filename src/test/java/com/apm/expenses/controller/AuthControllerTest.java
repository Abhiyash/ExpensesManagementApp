package com.apm.expenses.controller;

import com.apm.expenses.config.SecurityConfig;
import com.apm.expenses.config.TokenValidationFilter;
import com.apm.expenses.model.User;
import com.apm.expenses.service.AuthService;
import com.apm.expenses.service.TokenService;
import com.apm.expenses.utility.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, TokenValidationFilter.class, JwtUtil.class})
class AuthControllerTest {

    private static final String SIGNUP = "{\"username\":\"Abhiyash\",\"emailId\":\"a@a.com\",\"password\":\"123456789\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private TokenService tokenService;

    @Test
    void signupReturnsTheNewUserId() throws Exception {
        User user = new User();
        user.setId("user-1");
        when(authService.register(any())).thenReturn(user);

        postJson("/auth/signup", SIGNUP).andExpect(status().isCreated()).andExpect(content().string("user-1"));
    }

    @Test
    void signupWithATakenUsernameIsABadRequest() throws Exception {
        when(authService.register(any())).thenThrow(new IllegalArgumentException("Username already exists"));

        postJson("/auth/signup", SIGNUP).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Username already exists"));
    }

    @Test
    void signupWithAShortPasswordSaysWhatIsWrong() throws Exception {
        postJson("/auth/signup", SIGNUP.replace("123456789", "123")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("password: Password must be at least 8 characters long"));
    }

    @Test
    void signupWithoutADatabaseIsServiceUnavailable() throws Exception {
        when(authService.register(any())).thenThrow(new DataAccessResourceFailureException("Timed out"));

        postJson("/auth/signup", SIGNUP).andExpect(status().isServiceUnavailable());
    }

    @Test
    void loginWithAWrongPasswordIsUnauthorized() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("Invalid credentials"));

        postJson("/auth/login", "{\"username\":\"Abhiyash\",\"password\":\"wrong-password\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid credentials"));
    }

    @Test
    void otherEndpointsStillNeedAToken() throws Exception {
        mockMvc.perform(get("/expenses")).andExpect(status().isUnauthorized());
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).servletPath(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
