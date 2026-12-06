package data_access.supabase;

import entity.TriggerCategory;
import java.util.List;

/**
 * Every trigger category a user can choose in their preferences.
 *
 * <p>It is a copy of the {@code community_trigger_categories} table in Supabase (the list behind
 * "Add warning"), plus {@code heights}, which older preferences use. Preferences and community
 * warnings therefore share one vocabulary, matched by {@code name}.
 *
 * <p>The list lives in code rather than being read from Supabase so it is available before anyone
 * signs in and when the network is down. A category added to the table later must also be added
 * here; reading the table directly is planned future work.
 */
public final class TriggerCategoryCatalog {

  private static final List<TriggerCategory> ALL =
      List.of(
          new TriggerCategory("abandonment", "Parental abandonment"),
          new TriggerCategory("ableism", "Ableism"),
          new TriggerCategory("abortion", "Abortion"),
          new TriggerCategory("adoption", "Adoption / Foster care"),
          new TriggerCategory("alcohol", "Alcohol"),
          new TriggerCategory("animal_cruelty", "Animal cruelty"),
          new TriggerCategory("animal_injury", "Animal injury"),
          new TriggerCategory("antisemitism", "Antisemitism"),
          new TriggerCategory("baby_crying", "Baby crying"),
          new TriggerCategory("bats", "Bats"),
          new TriggerCategory("birds", "Birds"),
          new TriggerCategory("blood", "Blood"),
          new TriggerCategory("bodily_fluids", "Bodily fluids"),
          new TriggerCategory("body_horror", "Body horror"),
          new TriggerCategory("body_shaming", "Body shaming / Weight talk"),
          new TriggerCategory("bullying", "Bullying"),
          new TriggerCategory("cannibalism", "Cannibalism"),
          new TriggerCategory("car_accidents", "Car accidents"),
          new TriggerCategory("chewing_sounds", "Mouth sounds / Chewing"),
          new TriggerCategory("child_abuse", "Child abuse"),
          new TriggerCategory("child_death", "Death of a child"),
          new TriggerCategory("childbirth", "Childbirth"),
          new TriggerCategory("chronic_illness", "Chronic illness"),
          new TriggerCategory("claustrophobia", "Claustrophobia / Enclosed spaces"),
          new TriggerCategory("clowns", "Clowns"),
          new TriggerCategory("crowds", "Crowds"),
          new TriggerCategory("cults", "Cults"),
          new TriggerCategory("darkness", "Darkness"),
          new TriggerCategory("death", "Death"),
          new TriggerCategory("deep_water", "Deep water / Open ocean"),
          new TriggerCategory("dentists", "Dentist / Dental procedures"),
          new TriggerCategory("dissociation", "Dissociation"),
          new TriggerCategory("divorce", "Divorce / Separation"),
          new TriggerCategory("dogs", "Dogs"),
          new TriggerCategory("dolls", "Dolls / Mannequins"),
          new TriggerCategory("domestic_violence", "Domestic violence"),
          new TriggerCategory("drowning", "Drowning"),
          new TriggerCategory("drug_overdose", "Drug overdose"),
          new TriggerCategory("eating_disorders", "Eating disorders"),
          new TriggerCategory("emotional_abuse", "Emotional abuse / Gaslighting"),
          new TriggerCategory("explosions", "Explosions"),
          new TriggerCategory("extremism", "Extremism / Radicalization"),
          new TriggerCategory("eyes", "Eye injury / Eye-focused content"),
          new TriggerCategory("falling", "Falling / Heights"),
          new TriggerCategory("fire", "Fire / Burning"),
          new TriggerCategory("fireworks", "Fireworks"),
          new TriggerCategory("flashing_lights", "Flashing lights / Strobing"),
          new TriggerCategory("flickering", "Flickering visuals"),
          new TriggerCategory("gambling", "Gambling"),
          new TriggerCategory("genocide", "Genocide / Atrocities"),
          new TriggerCategory("gore", "Gore / Graphic injury"),
          new TriggerCategory("grief", "Grief / Loss"),
          new TriggerCategory("guns", "Guns / Gunshots"),
          new TriggerCategory("heights", "Heights"),
          new TriggerCategory("home_invasion", "Home invasion / Burglary"),
          new TriggerCategory("homophobia", "Homophobia / Transphobia"),
          new TriggerCategory("horror", "Horror"),
          new TriggerCategory("human_trafficking", "Human trafficking"),
          new TriggerCategory("immigration", "Immigration / Deportation"),
          new TriggerCategory("incarceration", "Incarceration"),
          new TriggerCategory("incest", "Incest"),
          new TriggerCategory("infertility", "Infertility"),
          new TriggerCategory("infidelity", "Infidelity / Cheating"),
          new TriggerCategory("insects", "Insects / Bugs"),
          new TriggerCategory("islamophobia", "Islamophobia"),
          new TriggerCategory("isolation", "Isolation"),
          new TriggerCategory("jump_scares", "Jump scares"),
          new TriggerCategory("kidnapping", "Kidnapping / Captivity"),
          new TriggerCategory("loud_noises", "Loud noises"),
          new TriggerCategory("medical_procedures", "Medical procedures / Surgery"),
          new TriggerCategory("medical_trauma", "Medical trauma"),
          new TriggerCategory("mental_illness", "Mental illness"),
          new TriggerCategory("miscarriage_of_justice", "Injustice / Wrongful conviction"),
          new TriggerCategory("natural_disasters", "Natural disasters"),
          new TriggerCategory("needles", "Needles / Injections"),
          new TriggerCategory("other", "Other"),
          new TriggerCategory("pandemic", "Pandemic / Epidemic"),
          new TriggerCategory("panic_attacks", "Panic attacks / Anxiety"),
          new TriggerCategory("pet_death", "Animal death / Pet loss"),
          new TriggerCategory("plane_crashes", "Plane crashes / Air travel"),
          new TriggerCategory("police_violence", "Police violence"),
          new TriggerCategory("political_content", "Political content"),
          new TriggerCategory("poverty", "Poverty / Homelessness"),
          new TriggerCategory("pregnancy", "Pregnancy"),
          new TriggerCategory("pregnancy_loss", "Pregnancy loss / Miscarriage"),
          new TriggerCategory("profanity", "Profanity"),
          new TriggerCategory("psychosis", "Psychosis / Hallucinations"),
          new TriggerCategory("ptsd", "PTSD / Flashbacks"),
          new TriggerCategory("public_speaking", "Public speaking"),
          new TriggerCategory("racism", "Racism"),
          new TriggerCategory("rats", "Rats / Rodents"),
          new TriggerCategory("religion", "Religious content"),
          new TriggerCategory("religious_trauma", "Religious trauma"),
          new TriggerCategory("repetitive_sounds", "Repetitive sounds"),
          new TriggerCategory("school_shootings", "School shootings"),
          new TriggerCategory("screaming", "Screaming / Crying"),
          new TriggerCategory("seizures", "Seizures"),
          new TriggerCategory("self_harm", "Self-harm"),
          new TriggerCategory("sensitive_imagery", "Graphic imagery"),
          new TriggerCategory("sexism", "Sexism / Misogyny"),
          new TriggerCategory("sexual_assault", "Sexual assault"),
          new TriggerCategory("sexual_content", "Sexual content"),
          new TriggerCategory("sharks", "Sharks / Deep sea creatures"),
          new TriggerCategory("sirens", "Sirens / Alarms"),
          new TriggerCategory("skin_conditions", "Skin conditions / Skin picking"),
          new TriggerCategory("slavery", "Slavery"),
          new TriggerCategory("slurs", "Slurs / Hate speech"),
          new TriggerCategory("smoking", "Smoking / Vaping"),
          new TriggerCategory("snakes", "Snakes"),
          new TriggerCategory("spiders", "Spiders"),
          new TriggerCategory("spinning_visuals", "Spinning / Disorienting visuals"),
          new TriggerCategory("spoilers", "Spoilers"),
          new TriggerCategory("stalking", "Stalking / Harassment"),
          new TriggerCategory("starvation", "Starvation / Famine"),
          new TriggerCategory("substance_use", "Substance use"),
          new TriggerCategory("sudden_noises", "Jump scares / Sudden sounds"),
          new TriggerCategory("suffocation", "Suffocation / Choking"),
          new TriggerCategory("suicide", "Suicide"),
          new TriggerCategory("supernatural", "Supernatural / Occult"),
          new TriggerCategory("teeth", "Teeth / Tooth loss"),
          new TriggerCategory("terminal_illness", "Terminal illness"),
          new TriggerCategory("terrorism", "Terrorism / Mass violence"),
          new TriggerCategory("thunder", "Thunderstorms"),
          new TriggerCategory("torture", "Torture"),
          new TriggerCategory("trypophobia", "Trypophobia"),
          new TriggerCategory("violence", "Violence"),
          new TriggerCategory("vomit", "Vomit"),
          new TriggerCategory("war", "War / Military combat"),
          new TriggerCategory("worms", "Worms / Maggots"));

  private TriggerCategoryCatalog() {}

  /**
   * Gets every category, sorted by name.
   *
   * @return an unmodifiable list of 129 categories
   */
  public static List<TriggerCategory> all() {
    return ALL;
  }
}
