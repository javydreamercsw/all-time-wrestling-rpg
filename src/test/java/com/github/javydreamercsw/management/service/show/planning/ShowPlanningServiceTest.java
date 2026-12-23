/*
* Copyright (C) 2026 Software Consulting Dreams LLC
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
package com.github.javydreamercsw.management.service.show.planning;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.javydreamercsw.base.domain.wrestler.Gender;
import com.github.javydreamercsw.management.domain.drama.DramaEvent;
import com.github.javydreamercsw.management.domain.drama.DramaEventSeverity;
import com.github.javydreamercsw.management.domain.drama.DramaEventType;
import com.github.javydreamercsw.management.domain.injury.Injury;
import com.github.javydreamercsw.management.domain.injury.InjurySeverity;
import com.github.javydreamercsw.management.domain.rivalry.Rivalry;
import com.github.javydreamercsw.management.domain.show.Show;
import com.github.javydreamercsw.management.domain.show.segment.Segment;
import com.github.javydreamercsw.management.domain.show.segment.SegmentRepository;
import com.github.javydreamercsw.management.domain.show.segment.SegmentResult;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRule;
import com.github.javydreamercsw.management.domain.show.segment.rule.SegmentRuleRepository;
import com.github.javydreamercsw.management.domain.show.segment.type.SegmentType;
import com.github.javydreamercsw.management.domain.show.template.ShowTemplate;
import com.github.javydreamercsw.management.domain.show.template.ShowTemplateRepository;
import com.github.javydreamercsw.management.domain.show.template.ShowTemplateSegmentAssignment;
import com.github.javydreamercsw.management.domain.show.type.ShowCategory;
import com.github.javydreamercsw.management.domain.show.type.ShowType;
import com.github.javydreamercsw.management.domain.title.*;
import com.github.javydreamercsw.management.domain.tournament.Tournament;
import com.github.javydreamercsw.management.domain.universe.Universe;
import com.github.javydreamercsw.management.domain.wrestler.Wrestler;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerRepository;
import com.github.javydreamercsw.management.domain.wrestler.WrestlerState;
import com.github.javydreamercsw.management.service.GameSettingService;
import com.github.javydreamercsw.management.service.drama.DramaEventService;
import com.github.javydreamercsw.management.service.faction.FactionService;
import com.github.javydreamercsw.management.service.feud.FeudScriptService;
import com.github.javydreamercsw.management.service.injury.InjuryService;
import com.github.javydreamercsw.management.service.npc.NpcService;
import com.github.javydreamercsw.management.service.rivalry.RivalryService;
import com.github.javydreamercsw.management.service.segment.SegmentService;
import com.github.javydreamercsw.management.service.segment.SegmentSummaryService;
import com.github.javydreamercsw.management.service.segment.type.SegmentTypeService;
import com.github.javydreamercsw.management.service.show.ShowService;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningContextDTO;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningDtoMapper;
import com.github.javydreamercsw.management.service.show.planning.dto.ShowPlanningRivalryDTO;
import com.github.javydreamercsw.management.service.title.BriefcaseCashInAdvisorService;
import com.github.javydreamercsw.management.service.title.ContenderSelectionService;
import com.github.javydreamercsw.management.service.title.TitleOpportunityService;
import com.github.javydreamercsw.management.service.title.TitleService;
import com.github.javydreamercsw.management.service.tournament.TournamentTemplateBookingService;
import com.github.javydreamercsw.management.service.wrestler.WrestlerService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.context.ApplicationEventPublisher;

class ShowPlanningServiceTest {

  @Mock private SegmentRepository segmentRepository;
  @Mock private WrestlerRepository wrestlerRepository;
  @Mock private WrestlerService wrestlerService;
  @Mock private SegmentTypeService segmentTypeService;

  @Mock private SegmentRuleRepository segmentRuleRepository;

  @Mock private ShowPlanningDtoMapper mapper;

  @Mock private RivalryService rivalryService;
  @Mock private TitleService titleService;
  @Mock private FactionService factionService;
  @Mock private ShowService showService;
  @Mock private SegmentSummaryService segmentSummaryService;
  @Mock private SegmentService segmentService;
  @Mock private NpcService npcService;
  @Mock private ApplicationEventPublisher eventPublisher;
  @Mock private TitleReignRepository titleReignRepository;
  @Mock private Clock clock;
  @Mock private InjuryService injuryService;
  @Mock private GameSettingService gameSettingService;
  @Mock private DramaEventService dramaEventService;
  @Mock private FeudScriptService feudScriptService;
  @Mock private ShowTemplateRepository showTemplateRepository;
  @Mock private TournamentTemplateBookingService tournamentTemplateBookingService;
  @Mock private TitleOpportunityService titleOpportunityService;
  @Mock private ContenderSelectionService contenderSelectionService;

  @Mock private BriefcaseCashInAdvisorService briefcaseCashInAdvisorService;

  @InjectMocks private ShowPlanningService showPlanningService;

  private Show show;
  private Wrestler activeWrestler;

  @BeforeEach
  public void setUp() {
    MockitoAnnotations.openMocks(this);

    lenient().when(dramaEventService.getRecentEvents()).thenReturn(List.of());
    lenient().when(gameSettingService.getConditionRestThreshold()).thenReturn(0);
    // Default beat injection: nothing injected, nothing withheld
    lenient()
        .when(feudScriptService.getUpcomingBeatDTOsWithExclusionsForShow(any(), anySet()))
        .thenReturn(new FeudScriptService.UpcomingBeatDTOs(List.of(), List.of()));
    // Intergender validation collaborators — default: unknown wrestlers/types resolve empty
    lenient().when(wrestlerRepository.findByName(any())).thenReturn(Optional.empty());
    lenient().when(segmentTypeService.findByName(any())).thenReturn(Optional.empty());
    lenient()
        .when(injuryService.getActiveInjuriesForWrestler(anyLong(), anyLong()))
        .thenReturn(List.of());
    // Canonical availability predicate (ATW-1nyv): everyone available unless a test stubs
    // an injury/condition to pull a specific wrestler out of the bookable set.
    lenient().when(wrestlerService.isAvailableForBooking(any(), any(), anyInt())).thenReturn(true);
    WrestlerState healthyState = new WrestlerState();
    healthyState.setPhysicalCondition(100);
    lenient().when(wrestlerService.getOrCreateState(anyLong(), anyLong())).thenReturn(healthyState);

    // Setup basic date handling
    LocalDate today = LocalDate.of(2025, 1, 1);
    Instant now = today.atStartOfDay(ZoneId.systemDefault()).toInstant();
    lenient().when(clock.instant()).thenReturn(now);
    lenient().when(clock.getZone()).thenReturn(ZoneId.systemDefault());

    ShowType showType = new ShowType();
    showType.setName("TV");
    showType.setExpectedMatches(3);
    showType.setExpectedPromos(2);

    Universe universe = new Universe();
    universe.setId(1L);

    show = new Show();
    show.setId(1L);
    show.setName("Test Show");
    show.setShowDate(today);
    show.setType(showType);
    show.setUniverse(universe);

    activeWrestler = new Wrestler();
    activeWrestler.setId(1L);
    activeWrestler.setName("Active NPC");
    activeWrestler.setActive(true);
    activeWrestler.setIsPlayer(false);
    activeWrestler.setGender(Gender.MALE);
  }

  @Test
  void testApproveSegmentsWithTitleAndRules() {
    ProposedSegment proposedSegment = new ProposedSegment();
    proposedSegment.setType("Singles Match");
    proposedSegment.setNarration("A great match");
    proposedSegment.setSummary("A summary of the match");
    proposedSegment.setNotes("AI should focus on technical wrestling");
    proposedSegment.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposedSegment.setWinners(List.of("Wrestler A"));
    proposedSegment.setIsTitleSegment(true);
    Title title = new Title();
    title.setId(1L);
    title.setName("World Championship");
    proposedSegment.setTitles(Set.of(title));
    proposedSegment.setRules(List.of("Rule 1"));

    when(segmentRepository.findByShow(show)).thenReturn(List.of());

    SegmentType segmentType = new SegmentType();
    segmentType.setName("Singles Match");
    when(segmentTypeService.findByName("Singles Match")).thenReturn(Optional.of(segmentType));

    Wrestler wrestlerA = new Wrestler();
    wrestlerA.setId(1L);
    wrestlerA.setName("Wrestler A");
    when(wrestlerRepository.findByName("Wrestler A")).thenReturn(Optional.of(wrestlerA));

    Wrestler wrestlerB = new Wrestler();
    wrestlerB.setId(2L);
    wrestlerB.setName("Wrestler B");
    when(wrestlerRepository.findByName("Wrestler B")).thenReturn(Optional.of(wrestlerB));

    SegmentRule rule1 = new SegmentRule();
    rule1.setId(1L);
    rule1.setName("Rule 1");
    when(segmentRuleRepository.findByName("Rule 1")).thenReturn(Optional.of(rule1));

    showPlanningService.approveSegments(show, List.of(proposedSegment));

    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    List<Segment> capturedSegments = segmentsCaptor.getValue();
    assertEquals(1, capturedSegments.size());
    Segment capturedSegment = capturedSegments.get(0);

    assertEquals("A great match", capturedSegment.getNarration());
    assertEquals("A summary of the match", capturedSegment.getSummary());
    assertEquals("AI should focus on technical wrestling", capturedSegment.getNotes());
    assertTrue(capturedSegment.getIsTitleSegment());
    assertEquals(1, capturedSegment.getTitles().size());
    assertEquals("World Championship", capturedSegment.getTitles().iterator().next().getName());
    assertEquals(1, capturedSegment.getSegmentRules().size());
    assertEquals("Rule 1", capturedSegment.getSegmentRules().iterator().next().getName());
    assertEquals(2, capturedSegment.getParticipants().size());
    assertEquals(1, capturedSegment.getWinners().size());
    assertEquals("Wrestler A", capturedSegment.getWinners().iterator().next().getName());
  }

  @Test
  void testApproveSegments_autoAttachesTypePairedTemplateRule() {
    // A PLE template with Abu Dhabi Rumble type paired with Rumble rules (AUTO_ATTACH).
    SegmentType rumbleType = new SegmentType();
    rumbleType.setId(10L);
    rumbleType.setName("Abu Dhabi Rumble");
    when(segmentTypeService.findByName("Abu Dhabi Rumble")).thenReturn(Optional.of(rumbleType));
    SegmentRule rumbleRule = new SegmentRule();
    rumbleRule.setId(20L);
    rumbleRule.setName("Rumble Rules");
    when(segmentRuleRepository.findByName("Rumble Rules")).thenReturn(Optional.of(rumbleRule));

    ShowType pleType = new ShowType();
    pleType.setName("PLE");
    ShowTemplate template = new ShowTemplate();
    template.setId(5L);
    template.setName("Big PLE");
    template.setShowType(pleType);
    ShowTemplateSegmentAssignment assignment = new ShowTemplateSegmentAssignment();
    assignment.setTemplate(template);
    assignment.setSegmentType(rumbleType);
    assignment.setSegmentRule(rumbleRule);
    assignment.setMode(ShowTemplateSegmentAssignment.AssignmentMode.AUTO_ATTACH);
    template.getSegmentAssignments().add(assignment);
    show.setTemplate(template);

    ProposedSegment proposed = new ProposedSegment();
    proposed.setType("Abu Dhabi Rumble");
    proposed.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposed.setWinners(List.of("Wrestler A"));

    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    when(wrestlerRepository.findByName("Wrestler A"))
        .thenReturn(Optional.of(wrestlerNamed(1L, "Wrestler A")));
    when(wrestlerRepository.findByName("Wrestler B"))
        .thenReturn(Optional.of(wrestlerNamed(2L, "Wrestler B")));

    showPlanningService.approveSegments(show, List.of(proposed));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    Segment saved = segmentsCaptor.getValue().get(0);
    assertEquals(
        1,
        saved.getSegmentRules().size(),
        "Type-paired AUTO_ATTACH rule must merge at approval time");
    assertEquals("Rumble Rules", saved.getSegmentRules().iterator().next().getName());
  }

  @Test
  void testApproveSegments_contenderDecidingAssignment_wiresContenderMatchAndTitle() {
    // A PLE template declaring "the Abu Dhabi Rumble decides the #1 contender for the
    // ATW World title" — the assignment carries contenderTitle (the January All Time
    // Rumble case) and approval must wire contenderMatch + attach the title so
    // adjudication designates the winner.
    SegmentType rumbleType = new SegmentType();
    rumbleType.setId(10L);
    rumbleType.setName("Abu Dhabi Rumble");
    when(segmentTypeService.findByName("Abu Dhabi Rumble")).thenReturn(Optional.of(rumbleType));

    Title worldTitle = new Title();
    worldTitle.setId(77L);
    worldTitle.setName("ATW World");
    worldTitle.setChampionshipType(ChampionshipType.SINGLE);

    ShowType pleType = new ShowType();
    pleType.setName("PLE");
    ShowTemplate template = new ShowTemplate();
    template.setId(5L);
    template.setName("All Time Rumble");
    template.setShowType(pleType);
    ShowTemplateSegmentAssignment assignment = new ShowTemplateSegmentAssignment();
    assignment.setTemplate(template);
    assignment.setSegmentType(rumbleType);
    assignment.setContenderTitle(worldTitle);
    assignment.setMode(ShowTemplateSegmentAssignment.AssignmentMode.AUTO_ATTACH);
    template.getSegmentAssignments().add(assignment);
    show.setTemplate(template);

    ProposedSegment proposed = new ProposedSegment();
    proposed.setType("Abu Dhabi Rumble");
    proposed.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposed.setWinners(List.of("Wrestler A"));

    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    when(wrestlerRepository.findByName("Wrestler A"))
        .thenReturn(Optional.of(wrestlerNamed(1L, "Wrestler A")));
    when(wrestlerRepository.findByName("Wrestler B"))
        .thenReturn(Optional.of(wrestlerNamed(2L, "Wrestler B")));

    showPlanningService.approveSegments(show, List.of(proposed));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    Segment saved = segmentsCaptor.getValue().get(0);
    assertTrue(
        saved.isContenderMatch(),
        "A contender-deciding assignment must flag the segment as a contender match");
    assertEquals(1, saved.getTitles().size(), "The configured title must attach to the segment");
    assertEquals("ATW World", saved.getTitles().iterator().next().getName());
    assertFalse(
        saved.getIsTitleSegment(),
        "The title is NOT on the line — the winner becomes the #1 contender");
  }

  @Test
  void testApproveSegments_contenderDecidingAssignment_skipsTitleSegmentsAndExistingFlags() {
    // An approved segment that is already a title segment (or already a contender match) keeps
    // its own semantics — the assignment must not downgrade a title match to a contender match.
    SegmentType rumbleType = new SegmentType();
    rumbleType.setId(10L);
    rumbleType.setName("Abu Dhabi Rumble");
    when(segmentTypeService.findByName("Abu Dhabi Rumble")).thenReturn(Optional.of(rumbleType));

    Title worldTitle = new Title();
    worldTitle.setId(77L);
    worldTitle.setName("ATW World");

    ShowType pleType = new ShowType();
    pleType.setName("PLE");
    ShowTemplate template = new ShowTemplate();
    template.setId(5L);
    template.setName("All Time Rumble");
    template.setShowType(pleType);
    ShowTemplateSegmentAssignment assignment = new ShowTemplateSegmentAssignment();
    assignment.setTemplate(template);
    assignment.setSegmentType(rumbleType);
    assignment.setContenderTitle(worldTitle);
    assignment.setMode(ShowTemplateSegmentAssignment.AssignmentMode.AUTO_ATTACH);
    template.getSegmentAssignments().add(assignment);
    show.setTemplate(template);

    ProposedSegment titleRumble = new ProposedSegment();
    titleRumble.setType("Abu Dhabi Rumble");
    titleRumble.setIsTitleSegment(true);
    titleRumble.setTitles(Set.of(worldTitle));
    titleRumble.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    titleRumble.setWinners(List.of("Wrestler A"));

    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    when(wrestlerRepository.findByName("Wrestler A"))
        .thenReturn(Optional.of(wrestlerNamed(1L, "Wrestler A")));
    when(wrestlerRepository.findByName("Wrestler B"))
        .thenReturn(Optional.of(wrestlerNamed(2L, "Wrestler B")));

    showPlanningService.approveSegments(show, List.of(titleRumble));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    Segment saved = segmentsCaptor.getValue().get(0);
    assertTrue(
        saved.getIsTitleSegment(),
        "An approved title segment must stay a title segment — the assignment never downgrades it");
    assertFalse(
        saved.isContenderMatch(), "A title segment must not also be flagged as a contender match");
  }

  @Test
  void testApproveSegments_ruleOnlyAutoAttach_appliesToAllMatchesAndDedupes() {
    SegmentType singles = new SegmentType();
    singles.setId(30L);
    singles.setName("One on One");
    when(segmentTypeService.findByName("One on One")).thenReturn(Optional.of(singles));
    SegmentRule themedRule = new SegmentRule();
    themedRule.setId(40L);
    themedRule.setName("Exploding Barbed Wire");
    when(segmentRuleRepository.findByName("Exploding Barbed Wire"))
        .thenReturn(Optional.of(themedRule));

    ShowTemplate template = new ShowTemplate();
    template.setId(6L);
    ShowTemplateSegmentAssignment ruleOnly = new ShowTemplateSegmentAssignment();
    ruleOnly.setTemplate(template);
    ruleOnly.setSegmentRule(themedRule);
    ruleOnly.setMode(ShowTemplateSegmentAssignment.AssignmentMode.AUTO_ATTACH);
    template.getSegmentAssignments().add(ruleOnly);
    show.setTemplate(template);

    // AI already proposed the same rule — must not duplicate.
    ProposedSegment withRule = new ProposedSegment();
    withRule.setType("One on One");
    withRule.setRules(List.of("Exploding Barbed Wire"));
    withRule.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    withRule.setWinners(List.of("Wrestler A"));
    ProposedSegment withoutRule = new ProposedSegment();
    withoutRule.setType("One on One");
    withoutRule.setTeams(List.of(List.of("Wrestler C"), List.of("Wrestler D")));
    withoutRule.setWinners(List.of("Wrestler C"));

    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    when(wrestlerRepository.findByName("Wrestler A"))
        .thenReturn(Optional.of(wrestlerNamed(1L, "Wrestler A")));
    when(wrestlerRepository.findByName("Wrestler B"))
        .thenReturn(Optional.of(wrestlerNamed(2L, "Wrestler B")));
    when(wrestlerRepository.findByName("Wrestler C"))
        .thenReturn(Optional.of(wrestlerNamed(3L, "Wrestler C")));
    when(wrestlerRepository.findByName("Wrestler D"))
        .thenReturn(Optional.of(wrestlerNamed(4L, "Wrestler D")));

    showPlanningService.approveSegments(show, List.of(withRule, withoutRule));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    List<Segment> saved = segmentsCaptor.getValue();
    assertEquals(
        1, saved.get(0).getSegmentRules().size(), "Already-proposed rule must not duplicate");
    assertEquals(
        1,
        saved.get(1).getSegmentRules().size(),
        "Rule-only AUTO_ATTACH rule must attach to every match segment");
  }

  private static Wrestler wrestlerNamed(Long id, String name) {
    Wrestler w = new Wrestler();
    w.setId(id);
    w.setName(name);
    return w;
  }

  @Test
  void testApproveSegments_tournamentFedBooking_replacesAiParticipants() {
    SegmentType rumbleType = new SegmentType();
    rumbleType.setId(10L);
    rumbleType.setName("Abu Dhabi Rumble");
    when(segmentTypeService.findByName("Abu Dhabi Rumble")).thenReturn(Optional.of(rumbleType));

    ShowTemplate template = new ShowTemplate();
    template.setId(5L);
    ShowTemplateSegmentAssignment assignment = new ShowTemplateSegmentAssignment();
    assignment.setTemplate(template);
    assignment.setSegmentType(rumbleType);
    assignment.setTournament(new Tournament());
    assignment.setMode(ShowTemplateSegmentAssignment.AssignmentMode.AUTO_ATTACH);
    template.getSegmentAssignments().add(assignment);
    show.setTemplate(template);

    ProposedSegment proposed = new ProposedSegment();
    proposed.setType("Abu Dhabi Rumble");
    proposed.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposed.setWinners(List.of("Wrestler A"));
    proposed.setSummary("AI summary");
    proposed.setNarration("AI narration");

    Segment tournamentBooked = new Segment();
    tournamentBooked.setSegmentType(rumbleType);
    Wrestler entrant = wrestlerNamed(9L, "Tournament Entrant");
    tournamentBooked.addParticipant(entrant, 1);
    tournamentBooked.setWinners(List.of(entrant));
    when(tournamentTemplateBookingService.bookTournamentFedSegment(assignment, rumbleType, show))
        .thenReturn(
            Optional.of(
                new TournamentTemplateBookingService.TournamentBooking(
                    tournamentBooked,
                    assignment.getTournament(),
                    "Round 1 — tournament-fed",
                    false,
                    null)));

    when(segmentRepository.findByShow(show)).thenReturn(List.of());

    showPlanningService.approveSegments(show, List.of(proposed));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    List<Segment> saved = segmentsCaptor.getValue();
    assertEquals(1, saved.size());
    // The tournament's booking replaces the AI-proposed participants entirely.
    assertEquals(
        "Tournament Entrant",
        saved.get(0).getParticipants().iterator().next().getWrestler().getName());
    assertEquals(1, saved.get(0).getWinners().size());
    assertEquals("Tournament Entrant", saved.get(0).getWinners().iterator().next().getName());
    // Proposal placement metadata is inherited.
    assertEquals(1, saved.get(0).getSegmentOrder());
    assertEquals("AI summary", saved.get(0).getSummary());
    assertEquals("AI narration", saved.get(0).getNarration());
  }

  @Test
  void testApproveSegments_tournamentFed_titleMatchAndContenderArms() {
    // The template path's title arms: a titleMatch=true booking flags the saved segment as a
    // title segment with the title attached (ShowPlanningService 631-635); a contender-designation
    // booking (titleMatch=false, title non-null) flags contenderMatch instead (636-641).
    SegmentType rumbleType = new SegmentType();
    rumbleType.setId(10L);
    rumbleType.setName("Abu Dhabi Rumble");
    when(segmentTypeService.findByName("Abu Dhabi Rumble")).thenReturn(Optional.of(rumbleType));

    ShowTemplate template = new ShowTemplate();
    template.setId(5L);
    ShowTemplateSegmentAssignment assignment = new ShowTemplateSegmentAssignment();
    assignment.setTemplate(template);
    assignment.setSegmentType(rumbleType);
    assignment.setTournament(new Tournament());
    assignment.setMode(ShowTemplateSegmentAssignment.AssignmentMode.AUTO_ATTACH);
    template.getSegmentAssignments().add(assignment);
    show.setTemplate(template);

    ProposedSegment proposed = new ProposedSegment();
    proposed.setType("Abu Dhabi Rumble");
    proposed.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposed.setWinners(List.of("Wrestler A"));

    SegmentType singlesType = new SegmentType();
    singlesType.setId(11L);
    singlesType.setName("One on One");
    Title title = new Title();
    title.setId(7L);
    title.setName("World Title");

    Segment titleMatchBooked = new Segment();
    titleMatchBooked.setSegmentType(singlesType);
    Wrestler titleEntrant = wrestlerNamed(9L, "Title Entrant");
    titleMatchBooked.addParticipant(titleEntrant, 1);
    titleMatchBooked.setWinners(List.of(titleEntrant));
    Segment contenderBooked = new Segment();
    contenderBooked.setSegmentType(singlesType);
    Wrestler contenderEntrant = wrestlerNamed(10L, "Contender Entrant");
    contenderBooked.addParticipant(contenderEntrant, 1);
    contenderBooked.setWinners(List.of(contenderEntrant));
    when(tournamentTemplateBookingService.bookTournamentFedSegment(assignment, rumbleType, show))
        .thenReturn(
            Optional.of(
                new TournamentTemplateBookingService.TournamentBooking(
                    titleMatchBooked,
                    assignment.getTournament(),
                    "Final — tournament-fed",
                    true,
                    title)));
    // Second approval: the same assignment books a contender-designation payoff.
    showPlanningService.approveSegments(show, List.of(proposed));
    when(tournamentTemplateBookingService.bookTournamentFedSegment(assignment, rumbleType, show))
        .thenReturn(
            Optional.of(
                new TournamentTemplateBookingService.TournamentBooking(
                    contenderBooked,
                    assignment.getTournament(),
                    "Final — tournament-fed",
                    false,
                    title)));
    showPlanningService.approveSegments(show, List.of(proposed));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository, times(2)).saveAll(segmentsCaptor.capture());
    List<List<Segment>> savedBatches = segmentsCaptor.getAllValues();
    Segment titleSegment = savedBatches.get(0).get(0);
    assertTrue(titleSegment.getIsTitleSegment(), "titleMatch=true → title segment");
    assertTrue(titleSegment.getTitles().contains(title));
    Segment contenderSegment = savedBatches.get(1).get(0);
    assertFalse(
        contenderSegment.getIsTitleSegment(), "contender designation is NOT a title segment");
    assertTrue(contenderSegment.isContenderMatch(), "contender designation flags contenderMatch");
    assertTrue(contenderSegment.getTitles().contains(title));
  }

  @Test
  void testApproveSegments_tournamentFallback_keepsAiParticipants() {
    SegmentType rumbleType = new SegmentType();
    rumbleType.setId(10L);
    rumbleType.setName("Abu Dhabi Rumble");
    when(segmentTypeService.findByName("Abu Dhabi Rumble")).thenReturn(Optional.of(rumbleType));

    ShowTemplate template = new ShowTemplate();
    template.setId(5L);
    ShowTemplateSegmentAssignment assignment = new ShowTemplateSegmentAssignment();
    assignment.setTemplate(template);
    assignment.setSegmentType(rumbleType);
    assignment.setTournament(new Tournament());
    assignment.setMode(ShowTemplateSegmentAssignment.AssignmentMode.AUTO_ATTACH);
    template.getSegmentAssignments().add(assignment);
    show.setTemplate(template);

    ProposedSegment proposed = new ProposedSegment();
    proposed.setType("Abu Dhabi Rumble");
    proposed.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposed.setWinners(List.of("Wrestler A"));

    // The tournament cannot supply participants — the AI path must proceed unchanged.
    when(tournamentTemplateBookingService.bookTournamentFedSegment(assignment, rumbleType, show))
        .thenReturn(Optional.empty());
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    when(wrestlerRepository.findByName("Wrestler A"))
        .thenReturn(Optional.of(wrestlerNamed(1L, "Wrestler A")));
    when(wrestlerRepository.findByName("Wrestler B"))
        .thenReturn(Optional.of(wrestlerNamed(2L, "Wrestler B")));

    showPlanningService.approveSegments(show, List.of(proposed));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    Segment saved = segmentsCaptor.getValue().get(0);
    assertEquals(
        2, saved.getParticipants().size(), "Fallback must keep the AI-proposed participants");
    assertEquals("Wrestler A", saved.getWinners().iterator().next().getName());
  }

  @Test
  void testApproveSegments_showAttachedTournamentBooking_addsExtraSegment() {
    // One-time show-attached tournament (ATW-xbn4): the trigger's bookings land on the card as
    // extra segments with order/date/title flags applied — the AI never proposes them.
    ShowTemplate template = new ShowTemplate();
    template.setId(5L);
    show.setTemplate(template);

    ProposedSegment proposed = new ProposedSegment();
    proposed.setType("One on One");
    proposed.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposed.setWinners(List.of("Wrestler A"));
    when(segmentTypeService.findByName("One on One")).thenReturn(Optional.of(new SegmentType()));
    when(wrestlerRepository.findByName("Wrestler A"))
        .thenReturn(Optional.of(wrestlerNamed(1L, "Wrestler A")));
    when(wrestlerRepository.findByName("Wrestler B"))
        .thenReturn(Optional.of(wrestlerNamed(2L, "Wrestler B")));

    SegmentType singlesType = new SegmentType();
    singlesType.setId(11L);
    singlesType.setName("One on One");
    Segment tournamentBooked = new Segment();
    tournamentBooked.setSegmentType(singlesType);
    Wrestler entrant = wrestlerNamed(9L, "Cup Entrant");
    tournamentBooked.addParticipant(entrant, 1);
    tournamentBooked.setWinners(List.of(entrant));
    Title title = new Title();
    title.setId(7L);
    title.setName("World Title");
    when(tournamentTemplateBookingService.bookShowAttachedTournamentSegments(show))
        .thenReturn(
            List.of(
                new TournamentTemplateBookingService.TournamentBooking(
                    tournamentBooked, new Tournament(), "Final — tournament-fed", true, title)));
    when(segmentRepository.findByShow(show)).thenReturn(List.of());

    showPlanningService.approveSegments(show, List.of(proposed));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    List<Segment> saved = segmentsCaptor.getValue();
    assertEquals(
        2, saved.size(), "The show-attached tournament's payoff joins the AI-proposed segment");
    Segment payoff = saved.get(1);
    assertEquals("Cup Entrant", payoff.getParticipants().iterator().next().getWrestler().getName());
    assertEquals(2, payoff.getSegmentOrder(), "Extra segment slots after the AI-proposed ones");
    assertTrue(payoff.getIsTitleSegment(), "Payoff title flags apply to the saved segment");
    assertTrue(payoff.getTitles().contains(title));
    verify(tournamentTemplateBookingService).bookShowAttachedTournamentSegments(show);
  }

  @Test
  void testApproveSegments_contenderDesignationBooking_setsContenderMatch() {
    // Contender-deciding tournament (ATW-ewrp): a booking with titleMatch=false but a non-null
    // title means CONTENDER DESIGNATION — the saved segment carries the title WITHOUT being a
    // title segment, flagged as a contender match so adjudication names the winner the #1
    // contender.
    ShowTemplate template = new ShowTemplate();
    template.setId(5L);
    show.setTemplate(template);

    ProposedSegment proposed = new ProposedSegment();
    proposed.setType("One on One");
    proposed.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposed.setWinners(List.of("Wrestler A"));
    when(segmentTypeService.findByName("One on One")).thenReturn(Optional.of(new SegmentType()));
    when(wrestlerRepository.findByName("Wrestler A"))
        .thenReturn(Optional.of(wrestlerNamed(1L, "Wrestler A")));
    when(wrestlerRepository.findByName("Wrestler B"))
        .thenReturn(Optional.of(wrestlerNamed(2L, "Wrestler B")));

    SegmentType singlesType = new SegmentType();
    singlesType.setId(11L);
    singlesType.setName("One on One");
    Segment tournamentBooked = new Segment();
    tournamentBooked.setSegmentType(singlesType);
    Wrestler entrant = wrestlerNamed(9L, "Cup Entrant");
    tournamentBooked.addParticipant(entrant, 1);
    tournamentBooked.setWinners(List.of(entrant));
    Title contenderTitle = new Title();
    contenderTitle.setId(8L);
    contenderTitle.setName("World Title");
    when(tournamentTemplateBookingService.bookShowAttachedTournamentSegments(show))
        .thenReturn(
            List.of(
                new TournamentTemplateBookingService.TournamentBooking(
                    tournamentBooked,
                    new Tournament(),
                    "Final — tournament-fed",
                    false,
                    contenderTitle)));
    when(segmentRepository.findByShow(show)).thenReturn(List.of());

    showPlanningService.approveSegments(show, List.of(proposed));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    Segment payoff = segmentsCaptor.getValue().get(1);
    assertFalse(payoff.getIsTitleSegment(), "Contender designation: the title is NOT on the line");
    assertTrue(payoff.isContenderMatch(), "The segment flags the contender designation");
    assertTrue(payoff.getTitles().contains(contenderTitle), "The title attaches for designation");
  }

  @Test
  void testApproveSegments_noTournamentAssignment_normalPathUnaffected() {
    SegmentType singles = new SegmentType();
    singles.setId(30L);
    singles.setName("One on One");
    when(segmentTypeService.findByName("One on One")).thenReturn(Optional.of(singles));

    ShowTemplate template = new ShowTemplate();
    template.setId(7L);
    // Template exists but has no tournament paired with this type.
    show.setTemplate(template);

    ProposedSegment proposed = new ProposedSegment();
    proposed.setType("One on One");
    proposed.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposed.setWinners(List.of("Wrestler A"));

    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    when(wrestlerRepository.findByName("Wrestler A"))
        .thenReturn(Optional.of(wrestlerNamed(1L, "Wrestler A")));
    when(wrestlerRepository.findByName("Wrestler B"))
        .thenReturn(Optional.of(wrestlerNamed(2L, "Wrestler B")));

    showPlanningService.approveSegments(show, List.of(proposed));

    verify(tournamentTemplateBookingService, never()).bookTournamentFedSegment(any(), any(), any());
    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    assertEquals(1, segmentsCaptor.getValue().size());
  }

  @Test
  void testGetShowPlanningContext_FiltersInactiveWrestlers() {
    // activeWrestler, show, universe, and showType are all set up in setUp()
    // This test documents that inactive wrestlers are excluded via WrestlerService.findAllFiltered
  }

  @Test
  void testGetShowPlanningContext() {
    // Given
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(new ArrayList<>());
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(rivalryService.getActiveRivalries()).thenReturn(new ArrayList<>());
    when(titleService.getActiveTitles()).thenReturn(new ArrayList<>());
    when(factionService.findAll()).thenReturn(new ArrayList<>());
    when(showService.getUpcomingShows(10)).thenReturn(new ArrayList<>());
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());

    ArgumentCaptor<ShowPlanningContext> showPlanningContextCaptor =
        ArgumentCaptor.forClass(ShowPlanningContext.class);

    // When
    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    // Then
    assertNotNull(result);
    verify(mapper).toDto(showPlanningContextCaptor.capture());
    ShowPlanningContext capturedContext = showPlanningContextCaptor.getValue();
    assertEquals("Test Show", capturedContext.getShowTemplate().getShowName());
    assertEquals(1, capturedContext.getFullRoster().size());
  }

  @Test
  void testGetShowPlanningContext_heldBriefcasesFeedTheContext() {
    // ATW-brrz: a held briefcase surfaces in the planning context as
    // "<holder> — <briefcase>" so the AI can propose cash-in angles.
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(new ArrayList<>());
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(rivalryService.getActiveRivalries()).thenReturn(new ArrayList<>());
    when(titleService.getActiveTitles()).thenReturn(new ArrayList<>());
    when(factionService.findAll()).thenReturn(new ArrayList<>());
    when(showService.getUpcomingShows(10)).thenReturn(new ArrayList<>());
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());

    TitleOpportunity held = new TitleOpportunity();
    held.setId(10L);
    held.setName("Time Vault briefcase");
    held.setWrestler(activeWrestler);
    when(titleOpportunityService.findHeld()).thenReturn(List.of(held));
    when(wrestlerRepository.findById(activeWrestler.getId()))
        .thenReturn(Optional.of(activeWrestler));

    showPlanningService.getShowPlanningContext(show);

    ArgumentCaptor<ShowPlanningContext> captor = ArgumentCaptor.forClass(ShowPlanningContext.class);
    verify(mapper).toDto(captor.capture());
    assertEquals(
        List.of(activeWrestler.getName() + " — Time Vault briefcase"),
        captor.getValue().getHeldBriefcases());
  }

  @Test
  void testGetShowPlanningContext_holderMissing_noBriefcaseLine() {
    // A briefcase whose holder cannot be re-read (deleted wrestler) contributes nothing.
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(new ArrayList<>());
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(rivalryService.getActiveRivalries()).thenReturn(new ArrayList<>());
    when(titleService.getActiveTitles()).thenReturn(new ArrayList<>());
    when(factionService.findAll()).thenReturn(new ArrayList<>());
    when(showService.getUpcomingShows(10)).thenReturn(new ArrayList<>());
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());

    TitleOpportunity orphaned = new TitleOpportunity();
    orphaned.setId(11L);
    orphaned.setName("Orphaned case");
    Wrestler ghost = new Wrestler();
    ghost.setId(999L);
    orphaned.setWrestler(ghost);
    when(titleOpportunityService.findHeld()).thenReturn(List.of(orphaned));
    when(wrestlerRepository.findById(999L)).thenReturn(Optional.empty());

    showPlanningService.getShowPlanningContext(show);

    ArgumentCaptor<ShowPlanningContext> captor = ArgumentCaptor.forClass(ShowPlanningContext.class);
    verify(mapper).toDto(captor.capture());
    assertTrue(captor.getValue().getHeldBriefcases().isEmpty());
  }

  @Test
  void testGetShowPlanningContext_healedInjuryDoesNotExcludeWrestler() {
    // ATW-978m: availability checks must consider ACTIVE injuries only. A healed injury is
    // history — a wrestler fully recovered must be bookable again.
    Injury healedInjury = new Injury();
    healedInjury.setId(7L);
    healedInjury.setHealedDate(Instant.now(clock));
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    lenient()
        .when(injuryService.getAllInjuriesForWrestler(anyLong(), anyLong()))
        .thenReturn(List.of(healedInjury)); // injury history contains the healed injury
    lenient()
        .when(injuryService.getActiveInjuriesForWrestler(anyLong(), anyLong()))
        .thenReturn(List.of()); // but nothing is active
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());

    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    assertNotNull(result);
    // The wrestler must survive the availability filter (full roster keeps him).
    ArgumentCaptor<ShowPlanningContext> captor = ArgumentCaptor.forClass(ShowPlanningContext.class);
    verify(mapper).toDto(captor.capture());
    assertEquals(1, captor.getValue().getFullRoster().size());
  }

  @Test
  void testGetShowPlanningContext_activeInjuryExcludesWrestler() {
    Injury activeInjury = new Injury();
    activeInjury.setId(8L);
    activeInjury.setHealedDate(null);
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    lenient()
        .when(injuryService.getActiveInjuriesForWrestler(anyLong(), anyLong()))
        .thenReturn(List.of(activeInjury));
    // The canonical predicate (ATW-1nyv) is what the planning service consults now.
    when(wrestlerService.isAvailableForBooking(eq(activeWrestler.getId()), eq(1L), anyInt()))
        .thenReturn(false);
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());

    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    ArgumentCaptor<ShowPlanningContext> captor = ArgumentCaptor.forClass(ShowPlanningContext.class);
    verify(mapper).toDto(captor.capture());
    // Active injury → wrestler unavailable → roster empty.
    assertEquals(0, captor.getValue().getFullRoster().size());
  }

  @Test
  void getShowPlanningContext_unavailableWrestlerNames_surfacesWithheldWrestlers() {
    // ATW-1nyv: the DTO exposes who was withheld (injury/rest) so UIs can surface the silent
    // absence instead of leaving the booker to wonder where a roster member went.
    Injury activeInjury = new Injury();
    activeInjury.setId(9L);
    activeInjury.setHealedDate(null);
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(injuryService.getActiveInjuriesForWrestler(activeWrestler.getId(), 1L))
        .thenReturn(List.of(activeInjury));
    when(wrestlerService.isAvailableForBooking(eq(activeWrestler.getId()), eq(1L), anyInt()))
        .thenReturn(false);
    ShowPlanningContextDTO dto = new ShowPlanningContextDTO();
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(dto);

    showPlanningService.getShowPlanningContext(show);

    assertEquals(
        List.of(activeWrestler.getName()),
        dto.getUnavailableWrestlerNames(),
        "Withheld wrestler must be surfaced to the booker");
  }

  @Test
  void getShowPlanningContext_rivalryWithInjuredParticipant_withheldFromContext() {
    // ATW-1nyv: a MUST_BOOK rivalry whose participant is injured must not reach the AI — the
    // classification would pressure the model into booking the injured wrestler to satisfy it.
    Wrestler healthy = new Wrestler();
    healthy.setId(2L);
    healthy.setName("Healthy Wrestler");
    Wrestler injured = new Wrestler();
    injured.setId(3L);
    injured.setName("Injured Wrestler");

    Rivalry rivalry = new Rivalry();
    rivalry.setId(55L);
    rivalry.setWrestler1(healthy);
    rivalry.setWrestler2(injured);
    rivalry.setHeat(15);
    rivalry.setPriority(1);

    Injury activeInjury = new Injury();
    activeInjury.setId(9L);
    activeInjury.setHealedDate(null);
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler, healthy, injured)); // pool includes the injured side
    when(injuryService.getActiveInjuriesForWrestler(injured.getId(), 1L))
        .thenReturn(List.of(activeInjury));
    when(wrestlerService.isAvailableForBooking(eq(injured.getId()), eq(1L), anyInt()))
        .thenReturn(false);
    when(rivalryService.getActiveRivalries()).thenReturn(List.of(rivalry));
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(List.of());
    when(titleService.getActiveTitles()).thenReturn(List.of());
    when(factionService.findAll()).thenReturn(List.of());
    when(showService.getUpcomingShows(10)).thenReturn(List.of());
    ShowPlanningContextDTO dto = new ShowPlanningContextDTO();
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(dto);

    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    assertTrue(
        result.getCurrentRivalries() == null || result.getCurrentRivalries().isEmpty(),
        "Rivalry with an unavailable participant must be withheld from the planning context");
    assertEquals(
        List.of("Injured Wrestler"),
        result.getUnavailableWrestlerNames(),
        "Injured wrestler must be surfaced as withheld");
  }

  @Test
  void getShowPlanningContext_injuredChampion_withholdsChampionship() {
    // ATW-1nyv: "every championship MUST be defended" is unachievable while the champion
    // recovers — the championship drops off the card context instead.
    Title title = new Title();
    title.setId(21L);
    title.setName("ATW Undisputed");
    Wrestler injuredChampion = new Wrestler();
    injuredChampion.setId(31L);
    injuredChampion.setName("Sidelined Champion");
    title.getCurrentChampions().add(injuredChampion);

    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler)); // champion NOT on the roster
    when(titleService.getActiveTitles()).thenReturn(List.of(title));
    when(titleReignRepository.findByTitleAndEndDateIsNull(title)).thenReturn(List.of());
    when(segmentRepository.findByTitle(title)).thenReturn(List.of());
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(List.of());
    when(rivalryService.getActiveRivalries()).thenReturn(List.of());
    when(factionService.findAll()).thenReturn(List.of());
    when(showService.getUpcomingShows(10)).thenReturn(List.of());
    ShowPlanningContextDTO dto = new ShowPlanningContextDTO();
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(dto);

    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    assertTrue(
        result.getChampionships() == null || result.getChampionships().isEmpty(),
        "Championship with an unavailable champion must be withheld from the context");
  }

  @Test
  void getShowPlanningContext_minorChampion_remainsBookableAndMarked() {
    Title title = new Title();
    title.setId(21L);
    title.setName("WOW Women");
    title.getCurrentChampions().add(activeWrestler);
    Injury minor = new Injury();
    minor.setSeverity(InjurySeverity.MINOR);
    when(injuryService.getActiveInjuriesForWrestler(activeWrestler.getId(), 1L))
        .thenReturn(List.of(minor));
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(titleService.getActiveTitles()).thenReturn(List.of(title));
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());

    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    ArgumentCaptor<ShowPlanningContext> captor = ArgumentCaptor.forClass(ShowPlanningContext.class);
    verify(mapper).toDto(captor.capture());
    assertEquals(List.of(activeWrestler), captor.getValue().getFullRoster());
    assertEquals(1, captor.getValue().getChampionships().size());
    assertEquals(List.of(activeWrestler.getName()), result.getMinorInjuredWrestlerNames());
  }

  @Test
  void getShowPlanningContext_heldBriefcaseOfInjuredHolder_scrubbed() {
    // ATW-1nyv: an injured wrestler cannot cash in — their held briefcase must not appear as a
    // cash-in proposal target.
    Wrestler injuredHolder = new Wrestler();
    injuredHolder.setId(41L);
    injuredHolder.setName("Hurt Holder");
    TitleOpportunity held = new TitleOpportunity();
    held.setId(50L);
    held.setName("Time Vault briefcase");
    held.setWrestler(injuredHolder);
    when(titleOpportunityService.findHeld()).thenReturn(List.of(held));

    Injury activeInjury = new Injury();
    activeInjury.setId(9L);
    activeInjury.setHealedDate(null);
    when(injuryService.getActiveInjuriesForWrestler(injuredHolder.getId(), 1L))
        .thenReturn(List.of(activeInjury));

    ShowPlanningContextDTO dto = new ShowPlanningContextDTO();
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(dto);

    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    assertTrue(
        result.getHeldBriefcases() == null || result.getHeldBriefcases().isEmpty(),
        "Briefcase held by an unavailable wrestler must be scrubbed from the context");
  }

  @Test
  void injuredParticipantWarnings_flagsInjuredAndLowConditionParticipants() {
    // ATW-1nyv: approval-time advisory — an unavailable participant (injury or low condition)
    // surfaces as a warning line naming the segment and the reason.
    Wrestler hurtA = new Wrestler();
    hurtA.setId(61L);
    hurtA.setName("Hurt A");
    Wrestler tiredB = new Wrestler();
    tiredB.setId(62L);
    tiredB.setName("Tired B");

    ProposedSegment seg = new ProposedSegment();
    seg.setType("Singles Match");
    seg.setTeams(List.of(List.of("Hurt A"), List.of("Tired B")));

    when(wrestlerRepository.findByName("Hurt A")).thenReturn(Optional.of(hurtA));
    when(wrestlerRepository.findByName("Tired B")).thenReturn(Optional.of(tiredB));
    Injury activeInjury = new Injury();
    activeInjury.setId(9L);
    activeInjury.setHealedDate(null);
    when(injuryService.getActiveInjuriesForWrestler(hurtA.getId(), 1L))
        .thenReturn(List.of(activeInjury));
    when(wrestlerService.isAvailableForBooking(eq(hurtA.getId()), eq(1L), anyInt()))
        .thenReturn(false);
    WrestlerState lowCondition = new WrestlerState();
    lowCondition.setPhysicalCondition(10);
    when(wrestlerService.getOrCreateState(tiredB.getId(), 1L)).thenReturn(lowCondition);
    when(wrestlerService.isAvailableForBooking(eq(tiredB.getId()), eq(1L), anyInt()))
        .thenReturn(false);
    when(gameSettingService.getConditionRestThreshold()).thenReturn(50);

    List<String> warnings = showPlanningService.injuredParticipantWarnings(show, List.of(seg));

    assertEquals(2, warnings.size(), "One warning per unavailable participant");
    assertTrue(warnings.get(0).contains("Hurt A"), "Injured wrestler must be named");
    assertTrue(warnings.get(0).contains("active injury"), "Injury reason must be stated");
    assertTrue(warnings.get(1).contains("Tired B"), "Low-condition wrestler must be named");
    assertTrue(
        warnings.get(1).contains("condition below rest threshold"),
        "Rest-threshold reason must be stated");
  }

  @Test
  void injuredParticipantWarnings_healthyParticipants_noWarnings() {
    ProposedSegment seg = new ProposedSegment();
    seg.setType("Singles Match");
    seg.setTeams(List.of(List.of(activeWrestler.getName()), List.of("Healthy Wrestler")));
    when(wrestlerRepository.findByName(any())).thenReturn(Optional.empty()); // unknown → silent

    List<String> warnings = showPlanningService.injuredParticipantWarnings(show, List.of(seg));

    assertTrue(warnings.isEmpty(), "Healthy/unknown participants must not warn");
  }

  @Test
  void validateCardWithShow_injuredRivalryParticipants_noMustBookWarning() {
    // ATW-1nyv: approval validation must not scold the booker for leaving an injured feud off
    // the card — the MUST_BOOK warning is suppressed when both participants are unavailable.
    Wrestler outA = new Wrestler();
    outA.setId(71L);
    outA.setName("Out A");
    Wrestler outB = new Wrestler();
    outB.setId(72L);
    outB.setName("Out B");
    Rivalry injuredRivalry = new Rivalry();
    injuredRivalry.setId(80L);
    injuredRivalry.setWrestler1(outA);
    injuredRivalry.setWrestler2(outB);
    injuredRivalry.setHeat(15);

    Injury activeInjury = new Injury();
    activeInjury.setId(9L);
    activeInjury.setHealedDate(null);
    when(injuryService.getActiveInjuriesForWrestler(outA.getId(), 1L))
        .thenReturn(List.of(activeInjury));
    when(injuryService.getActiveInjuriesForWrestler(outB.getId(), 1L))
        .thenReturn(List.of(activeInjury));
    when(wrestlerService.isAvailableForBooking(eq(outA.getId()), eq(1L), anyInt()))
        .thenReturn(false);
    when(wrestlerService.isAvailableForBooking(eq(outB.getId()), eq(1L), anyInt()))
        .thenReturn(false);
    when(rivalryService.getActiveRivalries()).thenReturn(List.of(injuredRivalry));

    CardValidationResult result =
        showPlanningService.validateCard(show, new ArrayList<>()); // card omits the rivalry

    assertTrue(result.isValid(), "No hard errors expected");
    assertTrue(
        result.getWarnings().isEmpty(),
        "A rivalry both of whose participants are unavailable must not MUST_BOOK-warn");
  }

  @Test
  void validateCardWithShow_availableRivalryParticipant_stillWarns() {
    // ATW-1nyv: suppression only applies when ALL participants are out — a rivalry with at
    // least one available side still generates MUST_BOOK pressure.
    Wrestler out = new Wrestler();
    out.setId(73L);
    out.setName("Out Only");
    Rivalry rivalry = new Rivalry();
    rivalry.setId(81L);
    rivalry.setWrestler1(activeWrestler);
    rivalry.setWrestler2(out);
    rivalry.setHeat(35); // HEATED band: still triggers the MUST_BOOK warning on the new scale

    Injury activeInjury = new Injury();
    activeInjury.setId(9L);
    activeInjury.setHealedDate(null);
    when(injuryService.getActiveInjuriesForWrestler(out.getId(), 1L))
        .thenReturn(List.of(activeInjury));
    when(wrestlerService.isAvailableForBooking(eq(out.getId()), eq(1L), anyInt()))
        .thenReturn(false);
    when(rivalryService.getActiveRivalries()).thenReturn(List.of(rivalry));

    CardValidationResult result = showPlanningService.validateCard(show, new ArrayList<>());

    assertFalse(
        result.getWarnings().isEmpty(),
        "A rivalry with an available participant must still MUST_BOOK-warn");
    assertTrue(result.getWarnings().get(0).contains("Active NPC"));
  }

  @Test
  void getShowPlanningContext_excludedBeat_surfacesWarningAndSuppressesRivalryHint() {
    // ATW-978m: a withheld beat must reach the booker (warning) and its rivalry must leave the
    // AI's unbooked-rivalry hints so no phantom match gets improvised for it.
    ShowPlanningRivalryDTO reserved = new ShowPlanningRivalryDTO();
    reserved.setId(731L);
    reserved.setName("Lashley vs Shelton");
    reserved.setHeat(25);
    reserved.setParticipants(List.of("Bobby Lashley", "Shelton Benjamin"));
    ShowPlanningRivalryDTO free = new ShowPlanningRivalryDTO();
    free.setId(42L);
    free.setName("Open challenge");
    free.setHeat(15);
    free.setParticipants(List.of("Randy Orton", "Kevin Owens"));

    FeudScriptService.BeatExclusion exclusion =
        new FeudScriptService.BeatExclusion(
            1, "Lashley vs Shelton Arc", List.of("Bobby Lashley"), 731L);
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(rivalryService.getActiveRivalries()).thenReturn(new ArrayList<>());
    when(titleService.getActiveTitles()).thenReturn(new ArrayList<>());
    when(factionService.findAll()).thenReturn(new ArrayList<>());
    when(showService.getUpcomingShows(10)).thenReturn(new ArrayList<>());
    ShowPlanningContextDTO dto = new ShowPlanningContextDTO();
    dto.setCurrentRivalries(new ArrayList<>(List.of(reserved, free)));
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(dto);
    when(feudScriptService.getUpcomingBeatDTOsWithExclusionsForShow(any(), anySet()))
        .thenReturn(new FeudScriptService.UpcomingBeatDTOs(List.of(), List.of(exclusion)));
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(new ArrayList<>());

    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    assertEquals(1, result.getExcludedBeatWarnings().size());
    assertTrue(result.getExcludedBeatWarnings().get(0).contains("Bobby Lashley"));
    // Reserved rivalry removed from the AI hints; the unrelated one stays.
    assertEquals(1, result.getCurrentRivalries().size());
    assertEquals(42L, result.getCurrentRivalries().get(0).getId());
  }

  @Test
  void getShowPlanningContext_noExcludedBeats_noWarnings() {
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(rivalryService.getActiveRivalries()).thenReturn(new ArrayList<>());
    when(titleService.getActiveTitles()).thenReturn(new ArrayList<>());
    when(factionService.findAll()).thenReturn(new ArrayList<>());
    when(showService.getUpcomingShows(10)).thenReturn(new ArrayList<>());
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(new ArrayList<>());

    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    assertTrue(result.getExcludedBeatWarnings().isEmpty());
  }

  @Test
  void getShowPlanningContext_previewsTournamentSlots() {
    // ATW-xbn4: show-attached tournament slots due on this card surface as preview rows in the
    // planning context — the booker sees them next to the scripted beats.
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(rivalryService.getActiveRivalries()).thenReturn(new ArrayList<>());
    when(titleService.getActiveTitles()).thenReturn(new ArrayList<>());
    when(factionService.findAll()).thenReturn(new ArrayList<>());
    when(showService.getUpcomingShows(10)).thenReturn(new ArrayList<>());
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(new ArrayList<>());
    when(feudScriptService.getUpcomingBeatDTOsWithExclusionsForShow(any(), anySet()))
        .thenReturn(new FeudScriptService.UpcomingBeatDTOs(List.of(), List.of()));
    Title payoffTitle = new Title();
    payoffTitle.setId(7L);
    payoffTitle.setName("Crown Cup Title");
    when(tournamentTemplateBookingService.previewShowAttachedTournamentSlots(show))
        .thenReturn(
            List.of(
                new TournamentTemplateBookingService.TournamentSlotPreview(
                    "Crown Cup",
                    "One on One",
                    "No DQ",
                    "Payoff final",
                    payoffTitle,
                    List.of(List.of("Champion"), List.of("Winner")))));

    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    assertEquals(1, result.getTournamentSlots().size());
    var slot = result.getTournamentSlots().get(0);
    assertEquals("Crown Cup", slot.getTournamentName());
    assertEquals("One on One", slot.getTypeName());
    assertEquals("No DQ", slot.getRuleName());
    assertEquals("Payoff final", slot.getShape());
    assertEquals("Crown Cup Title", slot.getTitleName());
    // The linked Title entity must survive the DTO mapping so the planning card can attach it
    // to the proposal (the title selector in the Edit dialog pre-selects it).
    assertEquals(payoffTitle, slot.getTitle());
    assertEquals(List.of(List.of("Champion"), List.of("Winner")), slot.getTeams());
  }

  @Test
  void approveSegments_tournamentConsentTrimmed_skipsTrimmedBooking() {
    // ATW-xbn4: Tournament-marker preview rows are consents. When the booker deletes a round row
    // from the card, the matching booking is trimmed too — here 2 round rows consent but only 1
    // One-on-One booking matches, so exactly one books.
    ShowTemplate template = new ShowTemplate();
    template.setId(5L);
    show.setTemplate(template);

    ProposedSegment consent = new ProposedSegment();
    consent.setType("One on One");
    consent.setSource("Tournament");
    // A second AI-proposed match stays on the card untouched.
    ProposedSegment proposed = new ProposedSegment();
    proposed.setType("One on One");
    proposed.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposed.setWinners(List.of("Wrestler A"));
    when(segmentTypeService.findByName("One on One")).thenReturn(Optional.of(new SegmentType()));
    when(wrestlerRepository.findByName("Wrestler A"))
        .thenReturn(Optional.of(wrestlerNamed(1L, "Wrestler A")));
    when(wrestlerRepository.findByName("Wrestler B"))
        .thenReturn(Optional.of(wrestlerNamed(2L, "Wrestler B")));

    SegmentType singlesType = new SegmentType();
    singlesType.setId(11L);
    singlesType.setName("One on One");
    Segment tournamentBooked = new Segment();
    tournamentBooked.setSegmentType(singlesType);
    Wrestler entrant = wrestlerNamed(9L, "Cup Entrant");
    tournamentBooked.addParticipant(entrant, 1);
    tournamentBooked.setWinners(List.of(entrant));
    when(tournamentTemplateBookingService.bookShowAttachedTournamentSegments(show))
        .thenReturn(
            List.of(
                new TournamentTemplateBookingService.TournamentBooking(
                    tournamentBooked, new Tournament(), "Round 1 — tournament-fed", false, null)));
    when(segmentRepository.findByShow(show)).thenReturn(List.of());

    showPlanningService.approveSegments(show, List.of(consent, proposed));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    List<Segment> saved = segmentsCaptor.getValue();
    // The consent row is stripped from the card; the AI segment + the consented booking remain.
    assertEquals(2, saved.size());
    assertEquals(
        "Cup Entrant", saved.get(1).getParticipants().iterator().next().getWrestler().getName());
    assertFalse(saved.get(1).getIsTitleSegment());
  }

  @Test
  void approveSegments_tagTeamWithEmptySecondTeam_rejected() {
    // ATW-978m: a team-type proposal with team 1 filled and team 2 empty would persist as a
    // phantom match with one side missing.
    ProposedSegment tag = new ProposedSegment();
    tag.setType("Tag Team");
    tag.setSummary("Main event tag");
    tag.setTeams(List.of(List.of("Wrestler A", "Wrestler B")));

    SegmentType tagType = new SegmentType();
    tagType.setName("Tag Team");
    tagType.setCode("tag_team");
    when(segmentTypeService.findByName("Tag Team")).thenReturn(Optional.of(tagType));
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    when(rivalryService.getActiveRivalries()).thenReturn(List.of());

    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () -> showPlanningService.approveSegments(show, List.of(tag)));
    assertTrue(ex.getMessage().contains("two teams"));
  }

  @Test
  void approveSegments_tagTeamWithBothTeamsFilled_approved() {
    ProposedSegment tag = new ProposedSegment();
    tag.setType("Tag Team");
    tag.setSummary("Main event tag");
    tag.setTeams(List.of(List.of("Wrestler A", "Wrestler B"), List.of("Wrestler C", "Wrestler D")));

    SegmentType tagType = new SegmentType();
    tagType.setName("Tag Team");
    tagType.setCode("tag_team");
    when(segmentTypeService.findByName("Tag Team")).thenReturn(Optional.of(tagType));
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    when(rivalryService.getActiveRivalries()).thenReturn(List.of());
    Wrestler a = new Wrestler();
    a.setId(1L);
    a.setName("Wrestler A");
    Wrestler b = new Wrestler();
    b.setId(2L);
    b.setName("Wrestler B");
    Wrestler c = new Wrestler();
    c.setId(3L);
    c.setName("Wrestler C");
    Wrestler d = new Wrestler();
    d.setId(4L);
    d.setName("Wrestler D");
    when(wrestlerRepository.findByName("Wrestler A")).thenReturn(Optional.of(a));
    when(wrestlerRepository.findByName("Wrestler B")).thenReturn(Optional.of(b));
    when(wrestlerRepository.findByName("Wrestler C")).thenReturn(Optional.of(c));
    when(wrestlerRepository.findByName("Wrestler D")).thenReturn(Optional.of(d));

    showPlanningService.approveSegments(show, List.of(tag));

    ArgumentCaptor<List<Segment>> captor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(captor.capture());
    assertEquals(4, captor.getValue().get(0).getParticipants().size());
  }

  @Test
  void approveSegments_tagTeamNamesOnlyResolvedViaEntityCode_approved() {
    // The AI sends display names ("Tag Team"); the check must resolve the type via the
    // SegmentType entity's authoritative code ("tag_team"), not just the raw string.
    ProposedSegment tag = new ProposedSegment();
    tag.setType("Tag Team");
    tag.setSummary("By the book");
    tag.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    tag.setTeamIds(List.of(List.of(1L), List.of(2L)));

    SegmentType tagType = new SegmentType();
    tagType.setName("Tag Team");
    tagType.setCode("tag_team");
    when(segmentTypeService.findByName("Tag Team")).thenReturn(Optional.of(tagType));
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    when(rivalryService.getActiveRivalries()).thenReturn(List.of());
    Wrestler a = new Wrestler();
    a.setId(1L);
    a.setName("Wrestler A");
    Wrestler b = new Wrestler();
    b.setId(2L);
    b.setName("Wrestler B");
    when(wrestlerRepository.findById(1L)).thenReturn(Optional.of(a));
    when(wrestlerRepository.findById(2L)).thenReturn(Optional.of(b));

    showPlanningService.approveSegments(show, List.of(tag));

    ArgumentCaptor<List<Segment>> captor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(captor.capture());
    assertEquals(2, captor.getValue().get(0).getParticipants().size());
  }

  @Test
  void approveSegments_pendingBeatParticipantsMatch_autoCompletesBeat() {
    // ATW-1csz: approval is the primary beat-completion path for beats with no target show.
    ProposedSegment match = new ProposedSegment();
    match.setType("Singles Match");
    match.setSummary("Arc beat");
    match.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));

    SegmentType matchType = new SegmentType();
    matchType.setName("Singles Match");
    when(segmentTypeService.findByName("Singles Match")).thenReturn(Optional.of(matchType));
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    when(rivalryService.getActiveRivalries()).thenReturn(List.of());
    Wrestler a = new Wrestler();
    a.setId(1L);
    a.setName("Wrestler A");
    Wrestler b = new Wrestler();
    b.setId(2L);
    b.setName("Wrestler B");
    when(wrestlerRepository.findByName("Wrestler A")).thenReturn(Optional.of(a));
    when(wrestlerRepository.findByName("Wrestler B")).thenReturn(Optional.of(b));

    showPlanningService.approveSegments(show, List.of(match));

    // Each saved card segment is offered to the beat auto-completion path, BEFORE the
    // target-show BOOKED flip.
    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<Segment>> saved = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(saved.capture());
    InOrder inOrder = inOrder(feudScriptService);
    inOrder.verify(feudScriptService).autoCompleteBeatForSegment(saved.getValue().get(0));
    inOrder.verify(feudScriptService).markBeatsBookedForShow(show);
  }

  @Test
  void testApproveSegments_duplicateParticipantErrorIdentifiesSegment() {
    // ATW-978m: the error must identify the offending segment by its grid-visible summary and
    // participants — a bare "segment 3" is unfindable, and deletions shift the numbering.
    ProposedSegment good = new ProposedSegment();
    good.setType("Match");
    good.setSummary("Opening tag");
    good.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));

    ProposedSegment bad = new ProposedSegment();
    bad.setType("Tag Team");
    bad.setSummary("Slaughter chaos");
    bad.setTeams(List.of(List.of("Sgt. Slaughter", "OMZ"), List.of("Sgt. Slaughter")));

    SegmentType matchType = new SegmentType();
    matchType.setName("Match");
    when(segmentTypeService.findByName("Match")).thenReturn(Optional.of(matchType));
    when(segmentTypeService.findByName("Tag Team")).thenReturn(Optional.empty());
    when(segmentRepository.findByShow(show)).thenReturn(List.of());

    IllegalArgumentException ex =
        assertThrows(
            IllegalArgumentException.class,
            () -> showPlanningService.approveSegments(show, List.of(good, bad)));

    String message = ex.getMessage();
    assertTrue(message.contains("2nd segment"), () -> "position: " + message);
    assertTrue(message.contains("Tag Team"), () -> "type: " + message);
    assertTrue(message.contains("Slaughter chaos"), () -> "summary: " + message);
    assertTrue(message.contains("Sgt. Slaughter, OMZ"), () -> "participants: " + message);
    assertFalse(message.contains("segment 3 ("), () -> "old label leaked: " + message);
  }

  @Test
  void testApproveSegments_resolvingNamesWinOverHallucinatedTeamIds() {
    // ATW-978m (day 2): the AI's teamIds referenced nonexistent rows (40, 25) while its teams
    // names were correct. ID-wins reconciliation replaced good names with "wrestler#40"
    // placeholders and pulled in a wrong (female) wrestler -> intergender validation failure.
    // Names that all resolve must win: teamIds are rebuilt from them.
    ProposedSegment proposedSegment = new ProposedSegment();
    proposedSegment.setType("Tag Team");
    proposedSegment.setTeams(List.of(List.of("The British Bulldog"), List.of("Rob Van Dam")));
    proposedSegment.setTeamIds(List.of(List.of(40L, 25L), List.of(1L, 33L))); // hallucinated

    SegmentType matchType = new SegmentType();
    matchType.setName("Tag Team");
    when(segmentTypeService.findByName("Tag Team")).thenReturn(Optional.of(matchType));

    Wrestler bulldog = new Wrestler();
    bulldog.setId(10L);
    bulldog.setName("The British Bulldog");
    bulldog.setGender(Gender.MALE);
    Wrestler rvd = new Wrestler();
    rvd.setId(1L);
    rvd.setName("Rob Van Dam");
    rvd.setGender(Gender.MALE);
    when(wrestlerRepository.findByName("The British Bulldog")).thenReturn(Optional.of(bulldog));
    when(wrestlerRepository.findByName("Rob Van Dam")).thenReturn(Optional.of(rvd));
    when(wrestlerRepository.findById(anyLong())).thenReturn(Optional.empty());

    showPlanningService.approveSegments(show, List.of(proposedSegment));

    ArgumentCaptor<List<Segment>> captor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(captor.capture());
    Segment saved = captor.getValue().get(0);

    // Names won: both wrestlers persisted by their true IDs; hallucinated ids never touched it.
    assertTrue(
        saved.getParticipants().stream()
            .anyMatch(p -> "The British Bulldog".equals(p.getWrestler().getName())));
    assertTrue(
        saved.getParticipants().stream()
            .anyMatch(p -> "Rob Van Dam".equals(p.getWrestler().getName())));
    // teamIds rebuilt from the resolving names.
    assertEquals(List.of(List.of(10L), List.of(1L)), proposedSegment.getTeamIds());
  }

  @Test
  void testApproveSegments_unresolvableNamesFallBackToTeamIds() {
    // Names blank/unresolvable (e.g. beat-DTO team or stale roster entry) -> teamIds are the
    // authority and names are derived from them; nonexistent ids are dropped with a warning.
    ProposedSegment proposedSegment = new ProposedSegment();
    proposedSegment.setType("One on One");
    proposedSegment.setTeams(List.of(List.of("wrestler#40"), List.of()));
    proposedSegment.setTeamIds(List.of(List.of(15L), List.of(12L)));

    SegmentType matchType = new SegmentType();
    matchType.setName("One on One");
    when(segmentTypeService.findByName("One on One")).thenReturn(Optional.of(matchType));

    Wrestler omz = new Wrestler();
    omz.setId(15L);
    omz.setName("OMZ");
    omz.setGender(Gender.MALE);
    Wrestler mukundi = new Wrestler();
    mukundi.setId(12L);
    mukundi.setName("Mukundi Shumba");
    mukundi.setGender(Gender.MALE);
    when(wrestlerRepository.findById(15L)).thenReturn(Optional.of(omz));
    when(wrestlerRepository.findById(12L)).thenReturn(Optional.of(mukundi));

    showPlanningService.approveSegments(show, List.of(proposedSegment));

    ArgumentCaptor<List<Segment>> captor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(captor.capture());
    Segment saved = captor.getValue().get(0);

    assertTrue(
        saved.getParticipants().stream().anyMatch(p -> "OMZ".equals(p.getWrestler().getName())));
    assertTrue(
        saved.getParticipants().stream()
            .anyMatch(p -> "Mukundi Shumba".equals(p.getWrestler().getName())));
    // Grid-visible names now match what will be saved.
    assertEquals(List.of(List.of("OMZ"), List.of("Mukundi Shumba")), proposedSegment.getTeams());
  }

  @Test
  void testApproveProposedSegments() {
    // Given
    ProposedSegment proposedSegment = new ProposedSegment();
    proposedSegment.setType("Match");
    proposedSegment.setSummary("A great match");
    proposedSegment.setNarration("Dynamic narration");
    proposedSegment.setTeams(List.of(List.of("Active NPC"), List.of("Another Wrestler")));
    proposedSegment.setWinners(List.of("Active NPC"));

    SegmentType matchType = new SegmentType();
    matchType.setName("Match");
    when(segmentTypeService.findByName("Match")).thenReturn(Optional.of(matchType));

    Wrestler anotherWrestler = new Wrestler();
    anotherWrestler.setName("Another Wrestler");
    when(wrestlerRepository.findByName("Active NPC")).thenReturn(Optional.of(activeWrestler));
    when(wrestlerRepository.findByName("Another Wrestler"))
        .thenReturn(Optional.of(anotherWrestler));

    // When
    showPlanningService.approveSegments(show, List.of(proposedSegment));

    // Then
    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());

    Segment savedSegment = segmentsCaptor.getValue().get(0);
    assertEquals(1, savedSegment.getSegmentOrder());
    assertEquals("Match", savedSegment.getSegmentType().getName());
    assertEquals("A great match", savedSegment.getSummary());
    assertEquals("Dynamic narration", savedSegment.getNarration());

    // Verify participants were synced
    assertEquals(2, savedSegment.getParticipants().size());
    assertTrue(
        savedSegment.getParticipants().stream()
            .anyMatch(p -> "Active NPC".equals(p.getWrestler().getName())));
    assertTrue(
        savedSegment.getParticipants().stream()
            .anyMatch(p -> "Another Wrestler".equals(p.getWrestler().getName())));

    // Verify winner was set
    assertEquals(1, savedSegment.getWinners().size());
    assertEquals("Active NPC", savedSegment.getWinners().get(0).getName());
  }

  @Test
  void testGetShowPlanningContextWithMissingUniverse() {
    // Given
    show.setUniverse(null);

    // When & Then
    assertThrows(
        IllegalStateException.class, () -> showPlanningService.getShowPlanningContext(show));
  }

  @Test
  void testGetShowPlanningContext_PleShowFlagsPropagated() {
    // Given
    ShowType pleShowType = new ShowType();
    pleShowType.setName("Premium Live Event (PLE)");
    pleShowType.setCategory(ShowCategory.PLE);

    ShowTemplate pleTemplate = new ShowTemplate();
    pleTemplate.setShowType(pleShowType);
    pleTemplate.setExpectedMatches(5);
    pleTemplate.setExpectedPromos(2);

    show.setTemplate(pleTemplate);

    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(new ArrayList<>());
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(rivalryService.getActiveRivalries()).thenReturn(new ArrayList<>());
    when(titleService.getActiveTitles()).thenReturn(new ArrayList<>());
    when(factionService.findAll()).thenReturn(new ArrayList<>());
    when(showService.getUpcomingShows(10)).thenReturn(new ArrayList<>());
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());

    ArgumentCaptor<ShowPlanningContext> contextCaptor =
        ArgumentCaptor.forClass(ShowPlanningContext.class);

    // When
    showPlanningService.getShowPlanningContext(show);

    // Then
    verify(mapper).toDto(contextCaptor.capture());
    assertTrue(contextCaptor.getValue().isPremiumLiveEvent());
  }

  @Test
  void testGetShowPlanningContext_NonPleShowFlagsFalse() {
    // Given — show has no template, isPremiumLiveEvent() returns false
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(new ArrayList<>());
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(rivalryService.getActiveRivalries()).thenReturn(new ArrayList<>());
    when(titleService.getActiveTitles()).thenReturn(new ArrayList<>());
    when(factionService.findAll()).thenReturn(new ArrayList<>());
    when(showService.getUpcomingShows(10)).thenReturn(new ArrayList<>());
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());

    ArgumentCaptor<ShowPlanningContext> contextCaptor =
        ArgumentCaptor.forClass(ShowPlanningContext.class);

    // When
    showPlanningService.getShowPlanningContext(show);

    // Then
    verify(mapper).toDto(contextCaptor.capture());
    assertFalse(contextCaptor.getValue().isPremiumLiveEvent());
  }

  @Test
  void getShowPlanningContext_populatesLastSegmentTypeOnRivalries() {
    // Given — a rivalry whose most recent completed segment was a Promo
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(new ArrayList<>());
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(titleService.getActiveTitles()).thenReturn(new ArrayList<>());
    when(factionService.findAll()).thenReturn(new ArrayList<>());
    when(showService.getUpcomingShows(10)).thenReturn(new ArrayList<>());

    Rivalry promoFeud = rivalryWithHeat(748L, "Gail Kim", "Abilene Maverick", 60);
    Rivalry matchFeud = rivalryWithHeat(704L, "Johnny All Time", "Shelton Benjamin", 30);
    when(rivalryService.getActiveRivalries()).thenReturn(List.of(promoFeud, matchFeud));

    // Mock the mapper like the real one: rivalry DTOs present, lastSegmentType unset
    ShowPlanningRivalryDTO promoDtoIn = new ShowPlanningRivalryDTO();
    promoDtoIn.setId(748L);
    ShowPlanningRivalryDTO matchDtoIn = new ShowPlanningRivalryDTO();
    matchDtoIn.setId(704L);
    ShowPlanningContextDTO dtoOut = new ShowPlanningContextDTO();
    dtoOut.setCurrentRivalries(new ArrayList<>(List.of(promoDtoIn, matchDtoIn)));
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(dtoOut);

    SegmentType promoType = new SegmentType();
    promoType.setName("Promo");
    SegmentType matchType = new SegmentType();
    matchType.setName("One on One");

    Segment promoSegment = new Segment();
    promoSegment.setSegmentType(promoType);
    Segment matchSegment = new Segment();
    matchSegment.setSegmentType(matchType);
    when(segmentRepository.findCompletedByRivalryId(748L)).thenReturn(List.of(promoSegment));
    when(segmentRepository.findCompletedByRivalryId(704L)).thenReturn(List.of(matchSegment));

    // When
    ShowPlanningContextDTO dto = showPlanningService.getShowPlanningContext(show);

    // Then
    assertEquals(
        "Promo",
        dto.getCurrentRivalries().stream()
            .filter(r -> r.getId().equals(748L))
            .findFirst()
            .orElseThrow()
            .getLastSegmentType(),
        "Last promo feud must carry Promo");
    assertEquals(
        "One on One",
        dto.getCurrentRivalries().stream()
            .filter(r -> r.getId().equals(704L))
            .findFirst()
            .orElseThrow()
            .getLastSegmentType(),
        "Last match feud must carry One on One");
  }

  @Test
  void getShowPlanningContext_rivalryNeverBooked_lastSegmentTypeNull() {
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(new ArrayList<>());
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(titleService.getActiveTitles()).thenReturn(new ArrayList<>());
    when(factionService.findAll()).thenReturn(new ArrayList<>());
    when(showService.getUpcomingShows(10)).thenReturn(new ArrayList<>());

    when(rivalryService.getActiveRivalries())
        .thenReturn(List.of(rivalryWithHeat(999L, "New Face", "New Heel", 15)));
    when(segmentRepository.findCompletedByRivalryId(anyLong())).thenReturn(List.of());

    ShowPlanningRivalryDTO neverBookedIn = new ShowPlanningRivalryDTO();
    neverBookedIn.setId(999L);
    ShowPlanningContextDTO dtoOut = new ShowPlanningContextDTO();
    dtoOut.setCurrentRivalries(new ArrayList<>(List.of(neverBookedIn)));
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(dtoOut);

    // When
    ShowPlanningContextDTO dto = showPlanningService.getShowPlanningContext(show);

    // Then
    assertNull(
        dto.getCurrentRivalries().getFirst().getLastSegmentType(),
        "Unbooked rivalry must have null lastSegmentType");
  }

  // --- validateCard tests ---

  private Rivalry rivalryWithHeat(long id, String w1Name, String w2Name, int heat) {
    Wrestler w1 = new Wrestler();
    w1.setId(id * 10);
    w1.setName(w1Name);
    Wrestler w2 = new Wrestler();
    w2.setId(id * 10 + 1);
    w2.setName(w2Name);
    Rivalry rivalry = new Rivalry();
    rivalry.setId(id);
    rivalry.setWrestler1(w1);
    rivalry.setWrestler2(w2);
    rivalry.setHeat(heat);
    return rivalry;
  }

  private void stubSegmentType(String name, String code) {
    SegmentType type = new SegmentType();
    type.setName(name);
    type.setCode(code);
    lenient().when(segmentTypeService.findByName(name)).thenReturn(Optional.of(type));
  }

  @Test
  void validateCard_bothTitleAndContenderFlags_isError() {
    // Given — a segment marked both as a title match and a #1 contender match: this dual
    // state adjudicates as a title change AND a contender rotation, swapping the champion
    // and the #1 contender.
    ProposedSegment bad = new ProposedSegment();
    bad.setType("One on One");
    bad.setIsTitleSegment(true);
    bad.setIsContenderMatch(true);

    CardValidationResult result = showPlanningService.validateCard(List.of(bad), List.of());

    assertFalse(result.isValid(), "Both flags set must be a hard error");
    assertTrue(result.getErrors().getFirst().contains("both a title match and a #1 contender"));
  }

  @Test
  void validateCard_contenderMatchWithTitleOnly_noError() {
    // Given — the legitimate contender-match shape: title attached (which title the winner
    // becomes #1 contender for), title NOT on the line, contender flag on.
    ProposedSegment good = new ProposedSegment();
    good.setType("One on One");
    good.setIsTitleSegment(false);
    good.setIsContenderMatch(true);

    CardValidationResult result = showPlanningService.validateCard(List.of(good), List.of());

    assertTrue(result.isValid(), "Contender flag alone is the desired state");
  }

  @Test
  void validateCard_contenderMatch_unrankedParticipant_isError() {
    // Given — a #1 contender match whose participant does not appear in the title's rankings
    // (tier filter with fallback) and is not a designated challenger: the AI must not book
    // wrestlers with no ranking claim into contender-deciding matches.
    Title title = new Title();
    title.setId(77L);
    title.setName("ATW World");
    when(titleService.getTitleById(77L)).thenReturn(Optional.of(title));
    doReturn(List.of())
        .when(contenderSelectionService)
        .contendersMissingRankingCriteria(any(), any());
    when(contenderSelectionService.contendersMissingRankingCriteria(eq(title), any()))
        .thenAnswer(inv -> {
          List<Wrestler> participants = inv.getArgument(1);
          return participants; // everyone fails
        });

    ProposedSegment bad = new ProposedSegment();
    bad.setType("One on One");
    bad.setIsTitleSegment(false);
    bad.setIsContenderMatch(true);
    bad.setContenderTitleId(77L);
    bad.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    when(wrestlerRepository.findByName("Wrestler A"))
        .thenReturn(Optional.of(wrestlerNamed(1L, "Wrestler A")));
    when(wrestlerRepository.findByName("Wrestler B"))
        .thenReturn(Optional.of(wrestlerNamed(2L, "Wrestler B")));

    CardValidationResult result = showPlanningService.validateCard(List.of(bad), List.of());

    assertFalse(result.isValid(), "Unranked contender-match participants are a hard error");
    assertTrue(
        result.getErrors().getFirst().contains("ranking criteria"),
        "The error must name the ranking-criteria gate");
  }

  @Test
  void validateCard_contenderMatch_rankedParticipant_noError() {
    Title title = new Title();
    title.setId(77L);
    title.setName("ATW World");
    when(titleService.getTitleById(77L)).thenReturn(Optional.of(title));
    when(contenderSelectionService.contendersMissingRankingCriteria(eq(title), any()))
        .thenReturn(List.of()); // everyone passes

    ProposedSegment good = new ProposedSegment();
    good.setType("One on One");
    good.setIsTitleSegment(false);
    good.setIsContenderMatch(true);
    good.setContenderTitleId(77L);
    good.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    when(wrestlerRepository.findByName("Wrestler A"))
        .thenReturn(Optional.of(wrestlerNamed(1L, "Wrestler A")));
    when(wrestlerRepository.findByName("Wrestler B"))
        .thenReturn(Optional.of(wrestlerNamed(2L, "Wrestler B")));

    CardValidationResult result = showPlanningService.validateCard(List.of(good), List.of());

    assertTrue(result.isValid(), "Ranked participants pass the gate");
  }

  @Test
  void validateCard_contenderMatch_tournamentSource_skipsGate() {
    // Tournament-fed payoff rows are entry-gated at tournament creation — mid-tournament
    // ranking shifts must not strand the final.
    Title title = new Title();
    title.setId(77L);
    title.setName("ATW World");
    when(titleService.getTitleById(77L)).thenReturn(Optional.of(title));

    ProposedSegment tournamentRow = new ProposedSegment();
    tournamentRow.setType("One on One");
    tournamentRow.setIsTitleSegment(false);
    tournamentRow.setIsContenderMatch(true);
    tournamentRow.setContenderTitleId(77L);
    tournamentRow.setSource("Tournament");
    tournamentRow.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    when(wrestlerRepository.findByName("Wrestler A"))
        .thenReturn(Optional.of(wrestlerNamed(1L, "Wrestler A")));
    when(wrestlerRepository.findByName("Wrestler B"))
        .thenReturn(Optional.of(wrestlerNamed(2L, "Wrestler B")));

    CardValidationResult result =
        showPlanningService.validateCard(List.of(tournamentRow), List.of());

    assertTrue(result.isValid(), "Tournament-sourced rows bypass the ranking gate");
  }

  @Test
  void validateCard_contenderMatch_briefcaseSource_skipsGate() {
    // Mirror of the tournament exemption: briefcase payoffs gate at cash-in, not at booking.
    Title title = new Title();
    title.setId(77L);
    title.setName("ATW World");
    when(titleService.getTitleById(77L)).thenReturn(Optional.of(title));

    ProposedSegment briefcaseRow = new ProposedSegment();
    briefcaseRow.setType("One on One");
    briefcaseRow.setIsTitleSegment(false);
    briefcaseRow.setIsContenderMatch(true);
    briefcaseRow.setContenderTitleId(77L);
    briefcaseRow.setSource("Briefcase");
    briefcaseRow.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));

    CardValidationResult result =
        showPlanningService.validateCard(List.of(briefcaseRow), List.of());

    assertTrue(result.isValid(), "Briefcase-sourced rows bypass the ranking gate");
  }

  @Test
  void validateCard_contenderMatch_unresolvableNames_isError() {
    // Names that resolve to nobody used to leave the participant list empty, so the ranking
    // gate had no one to reject and the card silently passed — the failure surfaced later at
    // approval's participant resolution. Validation now fails with the actionable cause.
    Title title = new Title();
    title.setId(77L);
    title.setName("ATW World");
    when(titleService.getTitleById(77L)).thenReturn(Optional.of(title));

    ProposedSegment ghost = new ProposedSegment();
    ghost.setType("One on One");
    ghost.setIsTitleSegment(false);
    ghost.setIsContenderMatch(true);
    ghost.setContenderTitleId(77L);
    ghost.setTeams(List.of(List.of("Ghost A"), List.of("Ghost B")));
    when(wrestlerRepository.findByName("Ghost A")).thenReturn(Optional.empty());
    when(wrestlerRepository.findByName("Ghost B")).thenReturn(Optional.empty());

    CardValidationResult result = showPlanningService.validateCard(List.of(ghost), List.of());

    assertFalse(result.isValid(), "Unresolvable names must fail validation, not pass silently");
    assertTrue(
        result.getErrors().getFirst().contains("Participants unresolvable"),
        "The error must name the unresolvable-participants cause");
    assertTrue(result.getErrors().getFirst().contains("Ghost A, Ghost B"));
  }

  @Test
  void validateCard_twoContenderMatchesForSameTitle_isError() {
    // A rule-only contender-deciding template assignment flags EVERY approved segment carrying
    // that rule; two qualifying segments both adjudicate as designations and the
    // last-adjudicated winner silently replaces the first. The card shape itself is ambiguous
    // regardless of where the flags came from — gate it.
    Title title = new Title();
    title.setId(77L);
    title.setName("ATW World");
    when(titleService.getTitleById(77L)).thenReturn(Optional.of(title));
    when(contenderSelectionService.contendersMissingRankingCriteria(eq(title), any()))
        .thenReturn(List.of());

    ProposedSegment first =
        contenderMatch(77L, "One on One", List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    ProposedSegment second =
        contenderMatch(77L, "One on One", List.of(List.of("Wrestler C"), List.of("Wrestler D")));
    when(wrestlerRepository.findByName(any())).thenReturn(Optional.of(wrestlerNamed(9L, "X")));

    CardValidationResult result =
        showPlanningService.validateCard(List.of(first, second), List.of());

    assertFalse(result.isValid(), "Two contender matches for one title must be a hard error");
    assertTrue(
        result.getErrors().getFirst().contains("Multiple #1 contender matches for 'ATW World'"));
    assertTrue(result.getErrors().getFirst().contains("One on One, One on One"));
  }

  @Test
  void validateCard_contenderMatchesForDifferentTitles_noError() {
    // Distinct titles on one card are legitimate (e.g. two mid-card titles each crowning a
    // challenger on the same show) — only same-title duplication is ambiguous.
    Title world = new Title();
    world.setId(77L);
    world.setName("ATW World");
    Title midcard = new Title();
    midcard.setId(88L);
    midcard.setName("ATW Midcard");
    when(titleService.getTitleById(77L)).thenReturn(Optional.of(world));
    when(titleService.getTitleById(88L)).thenReturn(Optional.of(midcard));
    when(contenderSelectionService.contendersMissingRankingCriteria(any(), any()))
        .thenReturn(List.of());

    ProposedSegment worldMatch =
        contenderMatch(77L, "One on One", List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    ProposedSegment midcardMatch =
        contenderMatch(88L, "One on One", List.of(List.of("Wrestler C"), List.of("Wrestler D")));
    when(wrestlerRepository.findByName(any())).thenReturn(Optional.of(wrestlerNamed(9L, "X")));

    CardValidationResult result =
        showPlanningService.validateCard(List.of(worldMatch, midcardMatch), List.of());

    assertTrue(result.isValid(), "Contender matches for different titles don't collide");
  }

  /** A #1 contender match row with resolved participants for validation tests. */
  private ProposedSegment contenderMatch(long titleId, String type, List<List<String>> teams) {
    ProposedSegment row = new ProposedSegment();
    row.setType(type);
    row.setIsTitleSegment(false);
    row.setIsContenderMatch(true);
    row.setContenderTitleId(titleId);
    row.setTeams(teams);
    return row;
  }

  @Test
  void validateCard_promoOnPromoCooldown_rivalryTagged_isError() {
    // Given — the rivalry's last completed segment was a Promo; the AI proposes another Promo
    // covering it.
    stubSegmentType("Promo", "promo");
    when(segmentRepository.findCompletedByRivalryId(748L)).thenReturn(List.of(promoSegment()));

    ProposedSegment promo = new ProposedSegment();
    promo.setType("Promo");
    promo.setRivalryId(748L);
    promo.setTeams(List.of(List.of("Gail Kim", "Abilene Maverick")));

    CardValidationResult result =
        showPlanningService.validateCard(
            List.of(promo), List.of(rivalryWithHeat(748L, "Gail Kim", "Abilene Maverick", 35)));

    assertFalse(result.isValid(), "A consecutive promo must be a hard error");
    assertTrue(result.getErrors().getFirst().contains("PROMO_COOLDOWN"));
  }

  @Test
  void validateCard_matchAfterPromo_noError() {
    // Given — last segment was a Promo, but this card books a match instead.
    stubSegmentType("Promo", "promo");
    stubSegmentType("One on One", "one_on_one");
    when(segmentRepository.findCompletedByRivalryId(748L)).thenReturn(List.of(promoSegment()));

    ProposedSegment match = new ProposedSegment();
    match.setType("One on One");
    match.setRivalryId(748L);
    match.setTeams(List.of(List.of("Gail Kim"), List.of("Abilene Maverick")));

    CardValidationResult result =
        showPlanningService.validateCard(
            List.of(match), List.of(rivalryWithHeat(748L, "Gail Kim", "Abilene Maverick", 35)));

    assertTrue(result.isValid(), "A match after a promo cooldown is the desired variety");
  }

  @Test
  void validateCard_promoButLastSegmentWasMatch_noError() {
    // Given — last segment was a match; a promo now is fine (that's the rotation).
    stubSegmentType("Promo", "promo");
    SegmentType matchType = new SegmentType();
    matchType.setName("One on One");
    Segment lastMatch = new Segment();
    lastMatch.setSegmentType(matchType);
    when(segmentRepository.findCompletedByRivalryId(748L)).thenReturn(List.of(lastMatch));

    ProposedSegment promo = new ProposedSegment();
    promo.setType("Promo");
    promo.setRivalryId(748L);
    promo.setTeams(List.of(List.of("Gail Kim", "Abilene Maverick")));

    CardValidationResult result =
        showPlanningService.validateCard(
            List.of(promo), List.of(rivalryWithHeat(748L, "Gail Kim", "Abilene Maverick", 35)));

    assertTrue(result.isValid());
  }

  private Segment promoSegment() {
    SegmentType promoType = new SegmentType();
    promoType.setName("Promo");
    promoType.setCode("promo");
    Segment segment = new Segment();
    segment.setSegmentType(promoType);
    return segment;
  }

  private void stubWrestler(String name, Gender gender) {
    Wrestler w = new Wrestler();
    w.setName(name);
    w.setGender(gender);
    lenient().when(wrestlerRepository.findByName(name)).thenReturn(Optional.of(w));
  }

  @Test
  void validateCard_intergenderDisabled_mixedMatch_isError() {
    when(gameSettingService.isIntergenderMatchesEnabled()).thenReturn(false);
    stubWrestler("Alpha", Gender.MALE);
    stubWrestler("Delta", Gender.FEMALE);
    ProposedSegment seg = new ProposedSegment();
    seg.setType("One on One");
    seg.setTeams(List.of(List.of("Alpha"), List.of("Delta")));

    CardValidationResult result = showPlanningService.validateCard(List.of(seg), List.of());

    assertFalse(result.isValid());
    assertTrue(result.getErrors().get(0).contains("Intergender matches are disabled"));
  }

  @Test
  void validateCard_intergenderDisabled_sameGenderMatch_noError() {
    when(gameSettingService.isIntergenderMatchesEnabled()).thenReturn(false);
    stubWrestler("Alpha", Gender.MALE);
    stubWrestler("Beta", Gender.MALE);
    ProposedSegment seg = new ProposedSegment();
    seg.setType("One on One");
    seg.setTeams(List.of(List.of("Alpha"), List.of("Beta")));

    assertTrue(showPlanningService.validateCard(List.of(seg), List.of()).isValid());
  }

  @Test
  void validateCard_intergenderDisabled_mixedPromo_isAllowed() {
    when(gameSettingService.isIntergenderMatchesEnabled()).thenReturn(false);
    stubWrestler("Alpha", Gender.MALE);
    stubWrestler("Delta", Gender.FEMALE);
    SegmentType promo = new SegmentType();
    promo.setName("Promo");
    promo.setCode("promo");
    when(segmentTypeService.findByName("Promo")).thenReturn(Optional.of(promo));
    ProposedSegment seg = new ProposedSegment();
    seg.setType("Promo");
    seg.setTeams(List.of(List.of("Alpha", "Delta")));

    assertTrue(showPlanningService.validateCard(List.of(seg), List.of()).isValid());
  }

  @Test
  void validateCard_intergenderEnabled_mixedMatch_noError() {
    when(gameSettingService.isIntergenderMatchesEnabled()).thenReturn(true);
    stubWrestler("Alpha", Gender.MALE);
    stubWrestler("Delta", Gender.FEMALE);
    ProposedSegment seg = new ProposedSegment();
    seg.setType("One on One");
    seg.setTeams(List.of(List.of("Alpha"), List.of("Delta")));

    assertTrue(showPlanningService.validateCard(List.of(seg), List.of()).isValid());
  }

  @Test
  void validateCard_noActiveRivalries_returnsNoErrors() {
    CardValidationResult result = showPlanningService.validateCard(List.of(), List.of());
    assertTrue(result.isValid());
    assertFalse(result.hasWarnings());
  }

  @Test
  void validateCard_rivalryBelowThreshold_notRequired() {
    Rivalry cold = rivalryWithHeat(1L, "Alpha", "Beta", 9);
    CardValidationResult result = showPlanningService.validateCard(List.of(), List.of(cold));
    assertTrue(result.isValid());
    assertFalse(result.hasWarnings());
  }

  @Test
  void validateCard_mustBookRivalry_missingFromCard_isWarningNotError() {
    Rivalry hot = rivalryWithHeat(1L, "Alpha", "Beta", 35);
    CardValidationResult result = showPlanningService.validateCard(List.of(), List.of(hot));
    assertTrue(result.isValid(), "MUST_BOOK should be a warning, not a hard error");
    assertTrue(result.hasWarnings());
    assertEquals(1, result.getWarnings().size());
    assertTrue(result.getWarnings().get(0).contains("Alpha"));
    assertTrue(result.getWarnings().get(0).contains("Beta"));
    assertTrue(result.getWarnings().get(0).contains("MUST_BOOK"));
  }

  @Test
  void validateCard_mustBookRivalry_bookedByParticipantNames_noWarning() {
    Rivalry hot = rivalryWithHeat(1L, "Alpha", "Beta", 35);
    ProposedSegment seg = new ProposedSegment();
    seg.setTeams(List.of(List.of("Alpha"), List.of("Beta")));
    CardValidationResult result = showPlanningService.validateCard(List.of(seg), List.of(hot));
    assertTrue(result.isValid());
    assertFalse(result.hasWarnings());
  }

  @Test
  void validateCard_mustBookRivalry_bookedByRivalryId_noWarning() {
    Rivalry hot = rivalryWithHeat(1L, "Alpha", "Beta", 35);
    ProposedSegment seg = new ProposedSegment();
    seg.setTeams(List.of(List.of("Alpha"), List.of("Beta")));
    seg.setRivalryId(1L);
    CardValidationResult result = showPlanningService.validateCard(List.of(seg), List.of(hot));
    assertTrue(result.isValid());
    assertFalse(result.hasWarnings());
  }

  @Test
  void validateCard_stipulationRequired_missingFromCard_isWarning() {
    Rivalry max = rivalryWithHeat(1L, "Alpha", "Beta", 85);
    CardValidationResult result = showPlanningService.validateCard(List.of(), List.of(max));
    assertTrue(result.isValid(), "Unbooked high-heat rivalry should be a warning, not an error");
    assertTrue(result.hasWarnings());
    assertTrue(result.getWarnings().get(0).contains("MUST_BOOK"));
  }

  @Test
  void validateCard_stipulationRequired_bookedWithoutStipulation_isError() {
    Rivalry max = rivalryWithHeat(1L, "Alpha", "Beta", 85);
    ProposedSegment seg = new ProposedSegment();
    seg.setTeams(List.of(List.of("Alpha"), List.of("Beta")));
    seg.setRules(List.of());
    CardValidationResult result = showPlanningService.validateCard(List.of(seg), List.of(max));
    assertFalse(result.isValid(), "Booked rivalry without stipulation should be a hard error");
    assertEquals(1, result.getErrors().size());
    assertTrue(result.getErrors().get(0).contains("STIPULATION_REQUIRED"));
  }

  @Test
  void validateCard_stipulationRequired_bookedWithStipulation_noError() {
    Rivalry max = rivalryWithHeat(1L, "Alpha", "Beta", 85);
    ProposedSegment seg = new ProposedSegment();
    seg.setTeams(List.of(List.of("Alpha"), List.of("Beta")));
    seg.setRules(List.of("Steel Cage"));
    CardValidationResult result = showPlanningService.validateCard(List.of(seg), List.of(max));
    assertTrue(result.isValid());
    assertFalse(result.hasWarnings());
  }

  @Test
  void approveSegments_withMustBookRivalryMissingFromCard_succeedsWithWarning() {
    // MUST_BOOK violations are now warnings — approval should proceed
    Rivalry hot = rivalryWithHeat(1L, "Alpha", "Beta", 35);
    when(rivalryService.getActiveRivalries()).thenReturn(List.of(hot));
    when(segmentRepository.findByShow(show)).thenReturn(List.of());

    ProposedSegment seg = new ProposedSegment();
    seg.setType("Match");
    seg.setTeams(List.of(List.of("Charlie"), List.of("Delta")));
    SegmentType matchType = new SegmentType();
    matchType.setName("Match");
    when(segmentTypeService.findByName("Match")).thenReturn(Optional.of(matchType));
    when(wrestlerRepository.findByName(any())).thenReturn(Optional.empty());

    // Should NOT throw — unbooked rivalries are advisory only
    showPlanningService.approveSegments(show, List.of(seg));
    verify(segmentRepository).saveAll(any());
  }

  /**
   * Regression test for ATW-a831: getShowPlanningContext() must not touch Title.titleReigns or
   * Title.segments (both LAZY) — instead it must query via TitleReignRepository and
   * SegmentRepository. This test passes a detached-like Title (no lazy collections initialized) and
   * verifies the repository methods are called, not the entity collections.
   */
  @Test
  void getShowPlanningContext_withActiveTitle_queriesRepoNotLazyCollections() {
    Title title = new Title();
    title.setId(99L);
    title.setName("ATW World"); // isActive defaults to true

    Wrestler champion = new Wrestler();
    champion.setId(5L);
    champion.setName("Test Champion");
    // Simulate a current champion via the EAGER getCurrentChampions path
    title.getCurrentChampions().add(champion);

    TitleReign reign = new TitleReign();
    reign.setStartDate(Instant.now().minusSeconds(86400 * 30));

    // Wire up the two repo queries that replaced the lazy collection accesses
    when(titleReignRepository.findByTitleAndEndDateIsNull(title)).thenReturn(List.of(reign));
    when(segmentRepository.findByTitle(title)).thenReturn(List.of());

    when(titleService.getActiveTitles()).thenReturn(List.of(title));
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(List.of());
    // ATW-1nyv: an unavailable champion withholds the championship from the context — the
    // champion must be on the (mocked) available roster for the title block to render.
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler, champion));
    when(rivalryService.getActiveRivalries()).thenReturn(List.of());
    when(factionService.findAll()).thenReturn(List.of());
    when(showService.getUpcomingShows(10)).thenReturn(List.of());
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());

    // Must not throw LazyInitializationException
    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);
    assertNotNull(result);

    // Verify the fix: repository queries used, not lazy collection accessors
    verify(titleReignRepository).findByTitleAndEndDateIsNull(title);
    verify(segmentRepository).findByTitle(title);
  }

  @Test
  void approveSegments_withTeamIds_assignsCorrectTeamNumbers() {
    Wrestler wrestlerA = new Wrestler();
    wrestlerA.setId(10L);
    wrestlerA.setName("Wrestler A");
    Wrestler wrestlerB = new Wrestler();
    wrestlerB.setId(20L);
    wrestlerB.setName("Wrestler B");

    ProposedSegment ps = new ProposedSegment();
    ps.setType("Tag Match");
    ps.setTeamIds(List.of(List.of(10L), List.of(20L)));
    // teams intentionally null — simulates AI-generated proposals that use IDs

    SegmentType tagMatch = new SegmentType();
    tagMatch.setName("Tag Match");
    when(segmentTypeService.findByName("Tag Match")).thenReturn(Optional.of(tagMatch));
    when(wrestlerRepository.findById(10L)).thenReturn(Optional.of(wrestlerA));
    when(wrestlerRepository.findById(20L)).thenReturn(Optional.of(wrestlerB));

    showPlanningService.approveSegments(show, List.of(ps));

    ArgumentCaptor<List<Segment>> captor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(captor.capture());
    Segment saved = captor.getValue().get(0);

    assertEquals(2, saved.getParticipants().size());
    saved
        .getParticipants()
        .forEach(p -> {
          if ("Wrestler A".equals(p.getWrestler().getName())) {
            assertEquals(1, p.getTeamNumber(), "Wrestler A must be on team 1");
          } else if ("Wrestler B".equals(p.getWrestler().getName())) {
            assertEquals(2, p.getTeamNumber(), "Wrestler B must be on team 2");
          }
        });
  }

  @Test
  void getShowPlanningContext_dramaEventsPopulatedAndFormatted() {
    Wrestler wrestler = new Wrestler();
    wrestler.setId(10L);
    wrestler.setName("El Fuego");
    // ATW-1nyv: drama events for wrestlers outside the bookable roster are scrubbed — El Fuego
    // must be available for the event to reach the prompt.

    DramaEvent event = new DramaEvent();
    event.setEventType(DramaEventType.BETRAYAL);
    event.setSeverity(DramaEventSeverity.MAJOR);
    event.setPrimaryWrestler(wrestler);
    event.setTitle("Turns on partner");
    event.setDescription("El Fuego attacked his longtime partner.");
    event.setEventDate(Instant.now());

    when(dramaEventService.getRecentEvents()).thenReturn(List.of(event));
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(List.of());
    // ATW-1nyv: El Fuego must be on the bookable roster for his drama event to reach the prompt.
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler, wrestler));
    when(rivalryService.getActiveRivalries()).thenReturn(List.of());
    when(titleService.getActiveTitles()).thenReturn(List.of());
    when(factionService.findAll()).thenReturn(List.of());
    when(showService.getUpcomingShows(10)).thenReturn(List.of());

    ShowPlanningContextDTO dto = new ShowPlanningContextDTO();
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(dto);

    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    assertFalse(result.getRecentDramaEvents().isEmpty(), "Drama events must be populated");
    String line = result.getRecentDramaEvents().get(0);
    assertTrue(line.contains("Betrayal"), "Event type display name must appear");
    assertTrue(line.contains("El Fuego"), "Wrestler name must appear");
    assertTrue(line.contains("Turns on partner"), "Title must appear");
    assertTrue(line.contains("El Fuego attacked"), "Description excerpt must appear");
  }

  @Test
  void getShowPlanningContext_outcomeMatrixResultEventsExcluded() {
    Wrestler wrestler = new Wrestler();
    wrestler.setId(11L);
    wrestler.setName("Iron Mike");
    // ATW-1nyv: the event wrestler must be on the bookable roster to survive the context scrub.

    DramaEvent kept = new DramaEvent();
    kept.setEventType(DramaEventType.BACKSTAGE_INCIDENT);
    kept.setSeverity(DramaEventSeverity.NEUTRAL);
    kept.setPrimaryWrestler(wrestler);
    kept.setTitle("Locker room tension");
    kept.setDescription("Words exchanged after the show.");
    kept.setEventDate(Instant.now());

    DramaEvent filtered = new DramaEvent();
    filtered.setEventType(DramaEventType.OUTCOME_MATRIX_RESULT);
    filtered.setSeverity(DramaEventSeverity.NEUTRAL);
    filtered.setPrimaryWrestler(wrestler);
    filtered.setTitle("Roll result");
    filtered.setDescription("Dice roll outcome.");
    filtered.setEventDate(Instant.now());

    when(dramaEventService.getRecentEvents()).thenReturn(List.of(kept, filtered));
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(List.of());
    // ATW-1nyv: Iron Mike must be on the bookable roster for his event to survive the scrub.
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler, wrestler));
    when(rivalryService.getActiveRivalries()).thenReturn(List.of());
    when(titleService.getActiveTitles()).thenReturn(List.of());
    when(factionService.findAll()).thenReturn(List.of());
    when(showService.getUpcomingShows(10)).thenReturn(List.of());
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());

    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    assertEquals(1, result.getRecentDramaEvents().size(), "OUTCOME_MATRIX_RESULT must be excluded");
    assertFalse(
        result.getRecentDramaEvents().get(0).contains("Roll result"),
        "Filtered event title must not appear");
    assertTrue(
        result.getRecentDramaEvents().get(0).contains("Locker room tension"),
        "Non-filtered event must appear");
  }

  @Test
  void getShowPlanningContext_noRecentEvents_emptyList() {
    when(dramaEventService.getRecentEvents()).thenReturn(List.of());
    when(segmentRepository.findBySegmentDateBetween(any(), any())).thenReturn(List.of());
    when(wrestlerService.findAllFiltered(any(), any(), anyLong(), (String) any(), any()))
        .thenReturn(List.of(activeWrestler));
    when(rivalryService.getActiveRivalries()).thenReturn(List.of());
    when(titleService.getActiveTitles()).thenReturn(List.of());
    when(factionService.findAll()).thenReturn(List.of());
    when(showService.getUpcomingShows(10)).thenReturn(List.of());
    when(mapper.toDto(any(ShowPlanningContext.class))).thenReturn(new ShowPlanningContextDTO());

    ShowPlanningContextDTO result = showPlanningService.getShowPlanningContext(show);

    assertNotNull(result.getRecentDramaEvents());
    assertTrue(result.getRecentDramaEvents().isEmpty());
  }

  @Test
  void approveSegments_withStipulationRequiredViolation_throws() {
    // A rivalry on the card with heat >= 30 but no rules must still be a hard block
    Rivalry hot = rivalryWithHeat(1L, "Alpha", "Beta", 85);
    when(rivalryService.getActiveRivalries()).thenReturn(List.of(hot));

    ProposedSegment seg = new ProposedSegment();
    seg.setType("Match");
    seg.setTeams(List.of(List.of("Alpha"), List.of("Beta")));
    seg.setRules(List.of()); // booked but no stipulation

    assertThrows(
        IllegalStateException.class, () -> showPlanningService.approveSegments(show, List.of(seg)));
  }

  // ── NPC briefcase cash-in approval (ATW-2b9u) ─────────────────────────────

  private BriefcaseCashInAdvisorService.BriefcaseProposal briefcaseProposal(
      TitleOpportunity opportunity, Title proposalTitle, Wrestler champion, int score) {
    return new BriefcaseCashInAdvisorService.BriefcaseProposal(
        opportunity, proposalTitle, List.of(champion), BriefcaseCashInMode.PLANNED, score);
  }

  private TitleOpportunity heldOpportunity(long id, Wrestler holder) {
    var opportunity = new TitleOpportunity();
    opportunity.setId(id);
    opportunity.setName("Time Vault briefcase");
    opportunity.setStatus(TitleOpportunityStatus.HELD);
    opportunity.setWrestler(holder);
    return opportunity;
  }

  private Title proposalTitle(long id, String name) {
    Title t = new Title();
    t.setId(id);
    t.setName(name);
    return t;
  }

  @Test
  void approveSegments_briefcasePlannedRow_booksCashInSegment() {
    when(gameSettingService.isNpcBriefcaseCashInEnabled()).thenReturn(true);
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    Wrestler champion = new Wrestler();
    champion.setId(2L);
    champion.setName("Reigning Champ");
    var opportunity = heldOpportunity(7L, activeWrestler);
    Title worldTitle = proposalTitle(11L, "ATW World");
    when(briefcaseCashInAdvisorService.proposalsFor(show))
        .thenReturn(List.of(briefcaseProposal(opportunity, worldTitle, champion, 80)));

    Segment cashInSegment = new Segment();
    cashInSegment.setId(555L);
    when(titleOpportunityService.cashIn(7L, 11L, 1L)).thenReturn(cashInSegment);

    ProposedSegment row = new ProposedSegment();
    row.setType("One on One");
    row.setSource(ProposedSegment.SOURCE_BRIEFCASE);
    row.setBriefcaseOpportunityId(7L);
    row.setBriefcaseMode(BriefcaseCashInMode.PLANNED);

    showPlanningService.approveSegments(show, List.of(row));

    verify(titleOpportunityService).cashIn(7L, 11L, 1L);
    ArgumentCaptor<List<Segment>> captor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(captor.capture());
    assertThat(captor.getValue()).contains(cashInSegment);
    assertEquals(1, cashInSegment.getSegmentOrder());
  }

  @Test
  void approveSegments_briefcaseAmbushRow_booksSegmentAfterChampionMatch() {
    when(gameSettingService.isNpcBriefcaseCashInEnabled()).thenReturn(true);
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    Wrestler champion = new Wrestler();
    champion.setId(2L);
    champion.setName("Reigning Champ");
    var opportunity = heldOpportunity(7L, activeWrestler);
    Title worldTitle = proposalTitle(11L, "ATW World");
    when(briefcaseCashInAdvisorService.proposalsFor(show))
        .thenReturn(List.of(briefcaseProposal(opportunity, worldTitle, champion, 80)));

    Segment ambushSegment = new Segment();
    ambushSegment.setId(556L);
    when(titleOpportunityService.bookAmbush(eq(7L), eq(11L), eq(1L), any(Segment.class)))
        .thenReturn(ambushSegment);

    // Champion's match is a kept card segment at order 2.
    ProposedSegment championMatch = new ProposedSegment();
    championMatch.setType("One on One");
    championMatch.setTeams(List.of(List.of("Reigning Champ"), List.of("Challenger")));
    ProposedSegment ambushRow = new ProposedSegment();
    ambushRow.setType("One on One");
    ambushRow.setSource(ProposedSegment.SOURCE_BRIEFCASE);
    ambushRow.setBriefcaseOpportunityId(7L);
    ambushRow.setBriefcaseMode(BriefcaseCashInMode.AMBUSH);

    when(wrestlerRepository.findByName("Reigning Champ")).thenReturn(Optional.of(champion));
    when(wrestlerRepository.findByName("Challenger")).thenReturn(Optional.empty());
    SegmentType singlesType = new SegmentType();
    singlesType.setName("One on One");
    when(segmentTypeService.findByName("One on One")).thenReturn(Optional.of(singlesType));

    showPlanningService.approveSegments(show, List.of(championMatch, ambushRow));

    // The champion's card match carries order 1; the ambush must slot in at order 2.
    ArgumentCaptor<Segment> championCaptor = ArgumentCaptor.forClass(Segment.class);
    verify(titleOpportunityService).bookAmbush(eq(7L), eq(11L), eq(1L), championCaptor.capture());
    assertEquals(1, championCaptor.getValue().getSegmentOrder());
    ArgumentCaptor<List<Segment>> captor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(captor.capture());
    assertThat(captor.getValue()).contains(ambushSegment);
    assertEquals(2, ambushSegment.getSegmentOrder());
    verify(titleOpportunityService, never()).cashIn(anyLong(), anyLong(), anyLong());
  }

  @Test
  void approveSegments_briefcaseRowDeleted_marksDecline() {
    when(gameSettingService.isNpcBriefcaseCashInEnabled()).thenReturn(true);
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    Wrestler champion = new Wrestler();
    champion.setId(2L);
    champion.setName("Reigning Champ");
    var opportunity = heldOpportunity(7L, activeWrestler);
    Title worldTitle = proposalTitle(11L, "ATW World");
    when(briefcaseCashInAdvisorService.proposalsFor(show))
        .thenReturn(List.of(briefcaseProposal(opportunity, worldTitle, champion, 80)));

    // Card contains NO briefcase row — the booker deleted it.
    showPlanningService.approveSegments(show, List.of());

    verify(titleOpportunityService).recordDecline(7L);
    verify(titleOpportunityService, never()).cashIn(anyLong(), anyLong(), anyLong());
  }

  @Test
  void approveSegments_briefcaseAmbushRowChampionRemovedFromCard_downgradesToPlanned() {
    when(gameSettingService.isNpcBriefcaseCashInEnabled()).thenReturn(true);
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    Wrestler champion = new Wrestler();
    champion.setId(2L);
    champion.setName("Reigning Champ");
    var opportunity = heldOpportunity(7L, activeWrestler);
    Title worldTitle = proposalTitle(11L, "ATW World");
    when(briefcaseCashInAdvisorService.proposalsFor(show))
        .thenReturn(List.of(briefcaseProposal(opportunity, worldTitle, champion, 80)));

    Segment cashInSegment = new Segment();
    cashInSegment.setId(557L);
    when(titleOpportunityService.cashIn(7L, 11L, 1L)).thenReturn(cashInSegment);

    // Kept AMBUSH row, but the champion's match was removed from the submitted card.
    ProposedSegment ambushRow = new ProposedSegment();
    ambushRow.setType("One on One");
    ambushRow.setSource(ProposedSegment.SOURCE_BRIEFCASE);
    ambushRow.setBriefcaseOpportunityId(7L);
    ambushRow.setBriefcaseMode(BriefcaseCashInMode.AMBUSH);

    showPlanningService.approveSegments(show, List.of(ambushRow));

    verify(titleOpportunityService).cashIn(7L, 11L, 1L);
    verify(titleOpportunityService, never()).bookAmbush(anyLong(), anyLong(), anyLong(), any());
  }

  @Test
  void approveSegments_briefcaseRunInRow_isInert() {
    when(gameSettingService.isNpcBriefcaseCashInEnabled()).thenReturn(true);
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    Wrestler champion = new Wrestler();
    champion.setId(2L);
    champion.setName("Reigning Champ");
    var opportunity = heldOpportunity(7L, activeWrestler);
    Title worldTitle = proposalTitle(11L, "ATW World");
    when(briefcaseCashInAdvisorService.proposalsFor(show))
        .thenReturn(List.of(briefcaseProposal(opportunity, worldTitle, champion, 80)));

    ProposedSegment runInRow = new ProposedSegment();
    runInRow.setType("One on One");
    runInRow.setSource(ProposedSegment.SOURCE_BRIEFCASE);
    runInRow.setBriefcaseOpportunityId(7L);
    runInRow.setBriefcaseMode(BriefcaseCashInMode.RUN_IN);

    showPlanningService.approveSegments(show, List.of(runInRow));

    verify(titleOpportunityService, never()).cashIn(anyLong(), anyLong(), anyLong());
    verify(titleOpportunityService, never()).bookAmbush(anyLong(), anyLong(), anyLong(), any());
    verify(titleOpportunityService, never()).recordDecline(anyLong());
  }

  @Test
  void approveSegments_staleBriefcaseRow_ignored() {
    when(gameSettingService.isNpcBriefcaseCashInEnabled()).thenReturn(true);
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    // No advisor candidates — the proposal lapsed (vacant title, cooldown, etc.).
    when(briefcaseCashInAdvisorService.proposalsFor(show)).thenReturn(List.of());

    ProposedSegment staleRow = new ProposedSegment();
    staleRow.setType("One on One");
    staleRow.setSource(ProposedSegment.SOURCE_BRIEFCASE);
    staleRow.setBriefcaseOpportunityId(9L);
    staleRow.setBriefcaseMode(BriefcaseCashInMode.PLANNED);

    showPlanningService.approveSegments(show, List.of(staleRow));

    verify(titleOpportunityService, never()).cashIn(anyLong(), anyLong(), anyLong());
    verify(titleOpportunityService, never()).recordDecline(anyLong());
  }

  @Test
  void approveSegments_briefcaseRowsExcludedFromValidation() {
    when(gameSettingService.isNpcBriefcaseCashInEnabled()).thenReturn(true);
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    // A participant-less Briefcase row would break card validation if it slipped through;
    // it must be stripped before the validators run.
    when(briefcaseCashInAdvisorService.proposalsFor(show)).thenReturn(List.of());

    ProposedSegment briefcaseRow = new ProposedSegment();
    briefcaseRow.setType("One on One");
    briefcaseRow.setSource(ProposedSegment.SOURCE_BRIEFCASE);
    briefcaseRow.setBriefcaseOpportunityId(7L);

    // No exception: the row never reaches validateCard/duplicate checks.
    showPlanningService.approveSegments(show, List.of(briefcaseRow));
  }

  @Test
  void approveSegments_briefcaseCashInFailure_doesNotFailApproval() {
    when(gameSettingService.isNpcBriefcaseCashInEnabled()).thenReturn(true);
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    Wrestler champion = new Wrestler();
    champion.setId(2L);
    champion.setName("Reigning Champ");
    var opportunity = heldOpportunity(7L, activeWrestler);
    Title worldTitle = proposalTitle(11L, "ATW World");
    when(briefcaseCashInAdvisorService.proposalsFor(show))
        .thenReturn(List.of(briefcaseProposal(opportunity, worldTitle, champion, 80)));
    when(titleOpportunityService.cashIn(7L, 11L, 1L))
        .thenThrow(new IllegalStateException("Title is vacant"));

    ProposedSegment row = new ProposedSegment();
    row.setType("One on One");
    row.setSource(ProposedSegment.SOURCE_BRIEFCASE);
    row.setBriefcaseOpportunityId(7L);
    row.setBriefcaseMode(BriefcaseCashInMode.PLANNED);

    // The approval completes; the failed cash-in is logged, not propagated.
    showPlanningService.approveSegments(show, List.of(row));

    verify(titleOpportunityService).cashIn(7L, 11L, 1L);
  }

  @Test
  void approveSegments_briefcaseSettingDisabled_fullyInert() {
    when(gameSettingService.isNpcBriefcaseCashInEnabled()).thenReturn(false);
    when(segmentRepository.findByShow(show)).thenReturn(List.of());
    Wrestler champion = new Wrestler();
    champion.setId(2L);
    champion.setName("Reigning Champ");
    var opportunity = heldOpportunity(7L, activeWrestler);
    Title worldTitle = proposalTitle(11L, "ATW World");
    when(briefcaseCashInAdvisorService.proposalsFor(show))
        .thenReturn(List.of(briefcaseProposal(opportunity, worldTitle, champion, 80)));

    // The advisor is never even consulted when the setting is off — and a deleted row is
    // not punished with a cooldown while the feature is disabled.
    showPlanningService.approveSegments(show, List.of());

    verify(briefcaseCashInAdvisorService, never()).proposalsFor(any());
    verify(titleOpportunityService, never()).recordDecline(anyLong());
  }

  @Test
  void approveSegments_bookedDrawClearsWinnersAndPersistsResult() {
    ProposedSegment proposed = new ProposedSegment();
    proposed.setType("Singles Match");
    proposed.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposed.setWinners(List.of("Wrestler A")); // AI named a winner too — must be cleared
    proposed.setResult(SegmentResult.DRAW);

    when(segmentRepository.findByShow(show)).thenReturn(List.of());

    SegmentType segmentType = new SegmentType();
    segmentType.setName("Singles Match");
    when(segmentTypeService.findByName("Singles Match")).thenReturn(Optional.of(segmentType));

    showPlanningService.approveSegments(show, List.of(proposed));

    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    Segment captured = segmentsCaptor.getValue().get(0);

    assertEquals(SegmentResult.DRAW, captured.getResult());
    assertTrue(captured.getWinners().isEmpty(), "a booked draw must not carry winners");
  }

  @Test
  void approveSegments_tournamentRowWithNonWinnersResultForcedToWinners() {
    ProposedSegment proposed = new ProposedSegment();
    proposed.setType("Singles Match");
    proposed.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposed.setWinners(List.of("Wrestler A"));
    proposed.setResult(SegmentResult.NO_CONTEST);
    proposed.setSource(ProposedSegment.SOURCE_TOURNAMENT);

    when(segmentRepository.findByShow(show)).thenReturn(List.of());

    SegmentType segmentType = new SegmentType();
    segmentType.setName("Singles Match");
    when(segmentTypeService.findByName("Singles Match")).thenReturn(Optional.of(segmentType));

    showPlanningService.approveSegments(show, List.of(proposed));

    // Tournament rows are consumed by the show-attached tournament booking block, not
    // saved directly — the guard is observable on the proposed row itself: a non-WINNERS
    // result is forced back to WINNERS so the bracket always resolves.
    assertEquals(SegmentResult.WINNERS, proposed.getResult(), "tournament matches must resolve");
  }

  @Test
  void approveSegments_localPlannerTitleDefense_resolvesTitleById() {
    // The local planner attaches the defended title by id (ATW-wbch) — approval must resolve
    // that id to the real Title entity and attach it to the saved segment.
    ProposedSegment proposed = new ProposedSegment();
    proposed.setType("Singles Match");
    proposed.setTeams(List.of(List.of("Wrestler A"), List.of("Wrestler B")));
    proposed.setWinners(List.of("Wrestler A"));
    proposed.setIsTitleSegment(true);
    proposed.setTitleId(42L);

    when(segmentRepository.findByShow(show)).thenReturn(List.of());

    SegmentType segmentType = new SegmentType();
    segmentType.setName("Singles Match");
    when(segmentTypeService.findByName("Singles Match")).thenReturn(Optional.of(segmentType));

    Wrestler wrestlerA = new Wrestler();
    wrestlerA.setId(1L);
    wrestlerA.setName("Wrestler A");
    when(wrestlerRepository.findByName("Wrestler A")).thenReturn(Optional.of(wrestlerA));
    Wrestler wrestlerB = new Wrestler();
    wrestlerB.setId(2L);
    wrestlerB.setName("Wrestler B");
    when(wrestlerRepository.findByName("Wrestler B")).thenReturn(Optional.of(wrestlerB));

    Title defendedTitle = new Title();
    defendedTitle.setId(42L);
    defendedTitle.setName("ATW Intertemporal");
    when(titleService.getTitleById(42L)).thenReturn(Optional.of(defendedTitle));

    showPlanningService.approveSegments(show, List.of(proposed));

    ArgumentCaptor<List<Segment>> segmentsCaptor = ArgumentCaptor.forClass(List.class);
    verify(segmentRepository).saveAll(segmentsCaptor.capture());
    Segment captured = segmentsCaptor.getValue().get(0);

    assertTrue(captured.getIsTitleSegment(), "The defense row stays a title segment");
    assertTrue(
        captured.getTitles().stream().anyMatch(t -> "ATW Intertemporal".equals(t.getName())),
        "The defended title resolves by id and attaches: " + captured.getTitles());
  }
}
