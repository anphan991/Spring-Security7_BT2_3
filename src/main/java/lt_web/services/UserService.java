package lt_web.services;

import java.util.List;
import java.util.Map;
import lt_web.dto.UserDTO;
import lt_web.entity.User;

public interface UserService {
    User login(String username, String password);
    User get(String username);
    User get(int id);
    User findByEmail(String email);
    default User findByUsernameOrEmail(String login) {
        User byUsername = get(login);
        return byUsername != null ? byUsername : findByEmail(login);
    }
    boolean register(String username, String password, String email, String fullname, String phone);
    boolean activateUser(String email);
    boolean resetPassword(String email, String rawPassword);
    boolean create(User user, String rawPassword);
    boolean update(User user, String rawPassword);
    User updateProfile(int userId, String fullName, String phone, String avatar);
    User updateEmail(int userId, String newEmail);
    void delete(int id);
    int migrateLegacyPasswords();
    boolean checkExistEmail(String email);
    boolean checkExistEmail(String email, int excludedId);
    boolean checkExistUsername(String username);
    boolean checkExistUsername(String username, int excludedId);
    boolean checkExistPhone(String phone);
    boolean checkExistPhone(String phone, int excludedId);
    List<User> getAll();

    List<User> findAll(int page, int pageSize);
    List<User> search(String keyword, Integer roleid, int page, int pageSize);
    int count();
    int countSearch(String keyword, Integer roleid);
    int countByRole(int roleid);
    int countByStatus(int status);

    default UserDTO toDto(User user) {
        if (user == null) {
            return null;
        }
        return UserDTO.builder()
                .id(user.getId())
                .username(user.getUserName())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .images(user.getImages())
                .roleid(user.getRoleid())
                .roleId(user.getRole() != null ? user.getRole().getId() : null)
                .roleName(user.getRoleName())
                .enabled(user.isEnabled())
                .status(user.getStatus())
                .createdDate(user.getCreatedDate())
                .createdAt(user.getCreatedAt())
                .build();
    }

    default Map<Integer, Long> countProductsByUsers() {
        return Map.of();
    }
}
