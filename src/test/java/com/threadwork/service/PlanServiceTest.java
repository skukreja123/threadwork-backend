package com.threadwork.service;

import com.threadwork.dto.PlanDtos.GrantRequest;
import com.threadwork.exception.ApiException;
import com.threadwork.model.Role;
import com.threadwork.model.User;
import com.threadwork.repository.ProGrantRepository;
import com.threadwork.repository.SavedDesignRepository;
import com.threadwork.repository.SettingRepository;
import com.threadwork.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/** The free plan and Naqsh Pro: limits, the monthly AI allowance, and giving Pro by hand. */
class PlanServiceTest {
  UserRepository users = mock(UserRepository.class);
  SavedDesignRepository designs = mock(SavedDesignRepository.class);
  ProGrantRepository grants = mock(ProGrantRepository.class);
  SettingRepository settings = mock(SettingRepository.class);
  PlanService plans = new PlanService(users, designs, grants, settings);
  User u = new User();

  @BeforeEach void setUp() {
    ReflectionTestUtils.setField(plans, "freeAi", 10);
    ReflectionTestUtils.setField(plans, "proAi", 100);
    ReflectionTestUtils.setField(plans, "freeDesigns", 10);
    ReflectionTestUtils.setField(plans, "proDesigns", 100);
    ReflectionTestUtils.setField(plans, "freeClean", 4);
    u.setId(UUID.randomUUID());
    u.setRole(Role.customer);
    when(users.findById(u.getId())).thenReturn(Optional.of(u));
    when(grants.save(any())).thenAnswer(i -> i.getArgument(0));
  }

  @Test void freeLimits() {
    assertThat(plans.aiLimit(u)).isEqualTo(10);
    assertThat(plans.designLimit(u)).isEqualTo(10);
    assertThat(u.currentPlan()).isEqualTo("free");
  }
  @Test void proLimits() {
    u.setProUntil(Instant.now().plus(Duration.ofDays(5)));
    assertThat(plans.aiLimit(u)).isEqualTo(100);
    assertThat(plans.designLimit(u)).isEqualTo(100);
    assertThat(u.currentPlan()).isEqualTo("pro");
  }
  @Test void endedProIsFree() {
    u.setProUntil(Instant.now().minus(Duration.ofDays(1)));
    assertThat(u.currentPlan()).isEqualTo("free");
    assertThat(plans.aiLimit(u)).isEqualTo(10);
  }
  @Test void staffHaveNoLimits() {
    u.setRole(Role.staff);
    assertThat(plans.aiLimit(u)).isNull();
    assertThat(plans.designLimit(u)).isNull();
  }
  @Test void aiCountStartsAgainEachMonth() {
    u.setAiUsed(7);
    u.setAiMonth("2001-01");
    assertThat(PlanService.aiUsed(u)).isZero();
    u.setAiMonth(PlanService.month());
    assertThat(PlanService.aiUsed(u)).isEqualTo(7);
  }
  @Test void eleventhFreeDesignAsksForPro() {
    when(designs.countByUserId(u.getId())).thenReturn(10L);
    assertThatThrownBy(() -> plans.checkCanSaveDesign(u.getId()))
        .isInstanceOf(ApiException.class).hasMessageContaining("Naqsh Pro")
        .extracting("status").isEqualTo(HttpStatus.PAYMENT_REQUIRED);
  }
  @Test void tenthFreeDesignIsFine() {
    when(designs.countByUserId(u.getId())).thenReturn(9L);
    assertThatCode(() -> plans.checkCanSaveDesign(u.getId())).doesNotThrowAnyException();
  }
  @Test void grantStartsTodayOnTheFreePlan() {
    plans.grant(UUID.randomUUID(), u.getId(), new GrantRequest(1, "JazzCash ref 1"));
    assertThat(u.isPro()).isTrue();
    assertThat(Duration.between(Instant.now(), u.getProUntil()).toDays()).isBetween(27L, 31L);
    verify(grants).save(any());
  }
  @Test void grantAddsToProThatHasNotEnded() {
    Instant end = Instant.now().plus(Duration.ofDays(10));
    u.setProUntil(end);
    plans.grant(UUID.randomUUID(), u.getId(), new GrantRequest(1, null));
    assertThat(Duration.between(end, u.getProUntil()).toDays()).isBetween(27L, 31L);
  }
  @Test void priceFallsBackWhenNotSet() {
    when(settings.findById(any())).thenReturn(Optional.empty());
    assertThat(plans.info().proPrice()).isEqualTo(599);
    assertThat(plans.info().freeAi()).isEqualTo(10);
  }
  @Test void priceFromTheAdmin() {
    when(settings.findById("pro_price")).thenReturn(Optional.of(new com.threadwork.model.Setting("pro_price", "799")));
    assertThat(plans.proPrice()).isEqualTo(799);
  }
  @Test void firstFourFreeImagesAreClean() {
    u.setCleanImages(2);
    when(users.useCleanImage(u.getId(), 4)).thenReturn(1);
    assertThat(plans.useCleanImage(u.getId())).isEqualTo(new com.threadwork.dto.PlanDtos.CleanImage(true, 1));
  }
  @Test void afterThatFreeImagesGetTheMark() {
    u.setCleanImages(4);
    when(users.useCleanImage(u.getId(), 4)).thenReturn(0);
    assertThat(plans.useCleanImage(u.getId()).clean()).isFalse();
  }
  @Test void proImagesAreAlwaysClean() {
    u.setProUntil(Instant.now().plus(Duration.ofDays(3)));
    assertThat(plans.useCleanImage(u.getId())).isEqualTo(new com.threadwork.dto.PlanDtos.CleanImage(true, null));
    verify(users, never()).useCleanImage(any(), anyInt());
  }
  @Test void revokeEndsProNow() {
    u.setProUntil(Instant.now().plus(Duration.ofDays(10)));
    plans.revoke(UUID.randomUUID(), u.getId());
    assertThat(u.isPro()).isFalse();
  }
}
