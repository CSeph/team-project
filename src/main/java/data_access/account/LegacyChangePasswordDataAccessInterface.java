package data_access.account;

import entity.account.User;

/** Legacy password-change operation for local user storage. */
public interface LegacyChangePasswordDataAccessInterface {
  /** Replaces a legacy account's password while retaining its existing profile information. */
  void changePassword(User user);
}
