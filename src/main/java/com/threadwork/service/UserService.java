package com.threadwork.service;
import com.threadwork.dto.UserDtos.AdminUserView;
import com.threadwork.exception.ApiException;
import com.threadwork.model.Role;
import com.threadwork.model.User;
import com.threadwork.repository.SavedDesignRepository;
import com.threadwork.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
@Service @RequiredArgsConstructor
public class UserService {
  private final UserRepository users;
  private final SavedDesignRepository designs;
  @Transactional(readOnly = true) public List<AdminUserView> list() {
    Map<UUID, Long> counts = new HashMap<>();
    for (Object[] row : designs.countPerUser()) counts.put((UUID) row[0], (Long) row[1]);
    return users.findAllByOrderByCreatedAtDesc().stream().map(u -> AdminUserView.from(u, counts.getOrDefault(u.getId(), 0L))).toList();
  }
  public AdminUserView view(User u) { return AdminUserView.from(u, designs.countByUserId(u.getId())); }
  @Transactional public AdminUserView changeRole(UUID actorId, UUID id, Role role) {
    if (actorId.equals(id)) throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot change your own role");
    User u = users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    u.setRole(role);
    return view(u);
  }
}
