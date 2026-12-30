/*
* Copyright (C) 2025 Software Consulting Dreams LLC
*
* This program is free software: you can redistribute it and/or modify
* it under the terms of the GNU General Public License as published by
* the Free Software Foundation, either version 3 of the License, or
* (at your option) any later version.
*
* This program is distributed in the hope that it will be useful,
* but WITHOUT ANY WARRANTY; without even the implied warranty of
* MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
* GNU General Public License for more details.
*
* You should have received a copy of the GNU General Public License
* along with this program.  If not, see <www.gnu.org>.
*/
package com.github.javydreamercsw.base.domain.account;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/** Entity representing a user account in the system. */
@Entity
@Table(name = "account")
@Getter
@Setter
@NoArgsConstructor
public class Account {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(unique = true, nullable = false, length = 50)
  @NotNull @Size(min = 3, max = 50) private String username;

  @Column(nullable = false)
  @NotNull @Size(min = 8, max = 100) // BCrypt encoded passwords are 60 chars
  private String password;

  @Column(unique = true, nullable = false, length = 100)
  @NotNull @Email private String email;

  @ManyToMany(fetch = FetchType.EAGER)
  @JoinTable(
      name = "account_roles",
      joinColumns = @JoinColumn(name = "account_id"),
      inverseJoinColumns = @JoinColumn(name = "role_id"))
  private Set<Role> roles = new HashSet<>();

  @Column(nullable = false)
  private boolean enabled = true;

  @Column(nullable = false)
  private boolean accountNonExpired = true;

  @Column(nullable = false)
  private boolean accountNonLocked = true;

  @Column(nullable = false)
  private boolean credentialsNonExpired = true;

  @Column(nullable = false)
  private int failedLoginAttempts = 0;

  @Column(length = 50)
  private String themePreference;

  @Column private Long activeWrestlerId;

  @Column(nullable = false)
  private Long legacyScore = 0L;

  @Column(nullable = false)
  private Long prestige = 0L;

  @Column(nullable = false)
  private Integer showsBooked = 0;

  @ManyToMany(fetch = FetchType.LAZY)
  @JoinTable(
      name = "account_achievement",
      joinColumns = @JoinColumn(name = "account_id"),
      inverseJoinColumns = @JoinColumn(name = "achievement_id"))
  // LAZY collection — serializing Account (e.g. Wrestler → account in a planning-context DTO)
  // after its session closed blew up here with a LazyInitializationException. Views that need
  // achievements read them directly (Hibernate.initialize inside their transaction).
  @JsonIgnore
  private Set<Achievement> achievements = new HashSet<>();

  @Column private LocalDateTime lockedUntil;

  @Column private LocalDateTime lastLogin;

  @Column private LocalDateTime previousLastLogin;

  /** External IdP identity bound to this account; NULL for username/password accounts. */
  @Column(name = "oauth_provider", length = 50)
  private String oauthProvider;

  /** IdP-side subject identifier; unique together with {@link #oauthProvider}. */
  @Column(name = "oauth_provider_id", length = 255)
  private String oauthProviderId;

  @CreationTimestamp
  @Column(nullable = false, updatable = false)
  private LocalDateTime createdDate;

  @UpdateTimestamp
  @Column(nullable = false)
  private LocalDateTime updatedDate;

  public Account(final String username, final String password, final String email) {
    this.username = username;
    this.password = password;
    this.email = email;
  }

  /**
   * Add a role to this account.
   *
   * @param role the role to add
   */
  public void addRole(final Role role) {
    roles.add(role);
  }

  /**
   * Check if this account has a specific role.
   *
   * @param roleName the role name to check
   * @return true if the account has the role
   */
  public boolean hasRole(final RoleName roleName) {
    return roles.stream().anyMatch(role -> role.getName() == roleName);
  }

  /** Increment failed login attempts counter. */
  public void incrementFailedAttempts() {
    this.failedLoginAttempts++;
  }

  /** Reset failed login attempts counter. */
  public void resetFailedAttempts() {
    this.failedLoginAttempts = 0;
    this.lockedUntil = null;
    this.accountNonLocked = true;
  }

  /**
   * Lock the account until a specific time.
   *
   * @param until the time until which the account is locked
   */
  public void lockUntil(final LocalDateTime until) {
    this.accountNonLocked = false;
    this.lockedUntil = until;
  }

  /**
   * Check if the account lock has expired.
   *
   * @return true if the account is unlocked or lock has expired
   */
  public boolean isLockExpired() {
    if (lockedUntil == null) {
      return true;
    }
    return LocalDateTime.now().isAfter(lockedUntil);
  }

  @Override
  public boolean equals(final Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof Account account)) {
      return false;
    }
    return Objects.equals(username, account.username);
  }

  @Override
  public int hashCode() {
    return Objects.hash(username);
  }

  @Override
  public String toString() {
    return "Account{"
        + "id="
        + id
        + ", username='"
        + username
        + "'"
        + ", email='"
        + email
        + "'"
        + ", enabled="
        + enabled
        + ", roles="
        + roles
        + '}';
  }
}
