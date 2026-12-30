package com.threadwork.service;

import com.threadwork.dto.WaitlistDtos.*;
import com.threadwork.exception.ApiException;
import com.threadwork.model.WaitlistEntry;
import com.threadwork.repository.WaitlistRepository;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/** The Founding 100: sign-ups by email or WhatsApp, a place in line, and no second place for the same person. */
class WaitlistServiceTest {
  WaitlistRepository repo = mock(WaitlistRepository.class);
  WaitlistService waitlist = new WaitlistService(repo);

  @Test void contactsAreStoredTheSameWayEachTime() {
    assertThat(WaitlistService.normalise(" Sahil@Example.COM ")).isEqualTo("sahil@example.com");
    assertThat(WaitlistService.normalise("0300-1234567")).isEqualTo("+923001234567");
    assertThat(WaitlistService.normalise("+92 300 1234567")).isEqualTo("+923001234567");
    assertThat(WaitlistService.normalise("923001234567")).isEqualTo("+923001234567");
    assertThat(WaitlistService.normalise("0044 7700 900123")).isEqualTo("+447700900123");
    assertThat(WaitlistService.normalise("hello")).isNull();
    assertThat(WaitlistService.normalise("12345")).isNull();
    assertThat(WaitlistService.normalise("a@b")).isNull();
  }

  @Test void newSignUpGetsTheNextPlace() {
    when(repo.findByContact("+923001234567")).thenReturn(Optional.empty());
    when(repo.saveAndFlush(any())).thenAnswer(i -> { WaitlistEntry e = i.getArgument(0); e.setId(37L); return e; });
    when(repo.countByIdLessThanEqual(37L)).thenReturn(37L);
    when(repo.count()).thenReturn(37L);
    JoinResult r = waitlist.join(new JoinRequest("Ayesha", "0300 1234567", "society", " Literary Society ", null));
    assertThat(r.place()).isEqualTo(37);
    assertThat(r.founding()).isTrue();
    assertThat(r.already()).isFalse();
    verify(repo).saveAndFlush(argThat(e -> e.getSociety().equals("Literary Society") && e.getContact().equals("+923001234567")));
  }

  @Test void signingUpAgainKeepsTheSamePlace() {
    WaitlistEntry had = new WaitlistEntry(); had.setId(5L); had.setContact("ali@example.com");
    when(repo.findByContact("ali@example.com")).thenReturn(Optional.of(had));
    when(repo.countByIdLessThanEqual(5L)).thenReturn(5L);
    when(repo.count()).thenReturn(80L);
    JoinResult r = waitlist.join(new JoinRequest("Ali", "ALI@example.com", "name", null, null));
    assertThat(r.place()).isEqualTo(5);
    assertThat(r.already()).isTrue();
    verify(repo, never()).saveAndFlush(any());
  }

  @Test void afterTheFirst100PeopleStillJoinButAreNotFounding() {
    when(repo.findByContact(any())).thenReturn(Optional.empty());
    when(repo.saveAndFlush(any())).thenAnswer(i -> { WaitlistEntry e = i.getArgument(0); e.setId(140L); return e; });
    when(repo.countByIdLessThanEqual(140L)).thenReturn(101L);
    when(repo.count()).thenReturn(101L);
    JoinResult r = waitlist.join(new JoinRequest("Zara", "zara@example.com", "own", null, null));
    assertThat(r.place()).isEqualTo(101);
    assertThat(r.founding()).isFalse();
  }

  @Test void badContactOrChoiceIsRefused() {
    assertThatThrownBy(() -> waitlist.join(new JoinRequest("X", "not a contact", "name", null, null)))
        .isInstanceOf(ApiException.class).hasMessageContaining("email address or a WhatsApp number");
    assertThatThrownBy(() -> waitlist.join(new JoinRequest("X", "x@example.com", "shoes", null, null)))
        .isInstanceOf(ApiException.class).hasMessageContaining("Choose what");
  }

  @Test void aBotFillingTheHiddenFieldIsNotSaved() {
    when(repo.count()).thenReturn(10L);
    JoinResult r = waitlist.join(new JoinRequest("Bot", "bot@example.com", "name", null, "http://spam"));
    assertThat(r.place()).isEqualTo(11);
    verify(repo, never()).saveAndFlush(any());
  }

  @Test void adminListNumbersEveryoneInOrder() {
    WaitlistEntry a = new WaitlistEntry(); a.setId(3L); a.setName("A"); a.setContact("a@example.com"); a.setWants("name");
    WaitlistEntry b = new WaitlistEntry(); b.setId(9L); b.setName("B"); b.setContact("+923001234567"); b.setWants("own");
    when(repo.findAllByOrderByIdAsc()).thenReturn(List.of(a, b));
    List<WaitlistView> v = waitlist.all();
    assertThat(v).extracting(WaitlistView::place).containsExactly(1L, 2L);
    assertThat(v.get(0).kind()).isEqualTo("email");
    assertThat(v.get(1).kind()).isEqualTo("whatsapp");
  }
}
