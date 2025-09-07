package gu.project.navigator.service;

import gu.project.navigator.mapper.UserMapper;
import gu.project.navigator.exception.NavigatorException;
import gu.project.navigator.exception.ErrorCode;
import gu.project.navigator.model.User;
import gu.project.navigator.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class AuthService {

    @Autowired
    private final UserMapper userMapper;

    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }


    private static final String EMAIL_REGEX = "^[\\w.-]+@[\\w.-]+\\.[A-Za-z]{2,}$";
    private static final String PHONE_REGEX = "^\\+?\\d{7,15}$";

    /**
     * 注册：login 可以是邮箱或手机号，name 可选
     */
    public void register(String login, String rawPassword, String name) {
        boolean isEmail = login.matches(EMAIL_REGEX);
        boolean isPhone = login.matches(PHONE_REGEX);
        if (!isEmail && !isPhone) {
            throw new NavigatorException(ErrorCode.PARAM_ERROR, "login 必须是有效的邮箱或手机号");
        }

        // 检查 login（邮箱/手机号/用户名）唯一
        if (userMapper.findByLogin(login) != null) {
            throw new NavigatorException(ErrorCode.USER_EXISTS, "该邮箱或手机号已被注册");
        }
        // 如果提供了用户名，再检查用户名是否已被占用
        if (name != null && !name.isBlank() && userMapper.findByLogin(name) != null) {
            throw ErrorCode.LOGIN_FAIL.ex("用户名/邮箱/手机号 或密码错误");
        }

        // 构造用户实体
        User u = new User();
        u.setName((name != null && !name.isBlank()) ? name : login);
        u.setPassword(passwordEncoder.encode(rawPassword));
        if (isEmail) {
            u.setEmail(login);
        } else {
            u.setPhoneNumber(login);
        }

        userMapper.insert(u);
    }

    public String login(String login, String rawPassword) {
        User u = userMapper.findByLogin(login);
        if (u == null || !passwordEncoder.matches(rawPassword, u.getPassword())) {
            throw new NavigatorException(ErrorCode.LOGIN_FAIL, "用户名/邮箱/手机号 或密码错误");
        }
        return jwtUtil.generateWithClaims(Map.of(
                "userId", u.getId(),
                "username", u.getName()
        ));
    }

}