import {StyleSheet} from 'react-native';

import {badgeShadow, fonts} from './base';

// Палитра фильтра из Figma
const FILTER_BG = '#F7F0DE';
const HEADER_TITLE = '#141413';
const SECTION_TITLE = '#4A4740';
const OPTION_BG = '#FDFBF7';
const OPTION_BORDER = '#CEBA9A';
const OPTION_TEXT = '#1E1C18';
const OPTION_ACTIVE_BG = 'rgba(107, 91, 62, 0.06)';
const OPTION_ACTIVE_BORDER = '#CBB895';
const PROMO_BADGE_BG = '#DEC698';
const PROMO_BADGE_TEXT = '#3B2F17';
const PROMO_CARD_BG = '#E8DECA';
const PRIMARY_DARK = '#6C5C3D';

export const filterStyles = StyleSheet.create({
  // === Container ===
  safeArea: {flex: 1, backgroundColor: FILTER_BG},
  container: {flex: 1, backgroundColor: FILTER_BG},
  scrollContent: {paddingBottom: 120},

  // === Header ===
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: 24,
    paddingTop: 20,
    paddingBottom: 28,
  },
  headerTitle: {
    fontFamily: fonts.bold,
    fontSize: 34,
    lineHeight: 51,
    fontWeight: '700',
    letterSpacing: -0.85,
    color: HEADER_TITLE,
  },
  closeButton: {
    width: 40,
    height: 40,
    justifyContent: 'center',
    alignItems: 'center',
  },
  closeButtonText: {
    fontSize: 24,
    lineHeight: 28,
    color: HEADER_TITLE,
    fontFamily: fonts.regular,
  },

  // === Content ===
  content: {
    paddingHorizontal: 24,
    gap: 36,
  },

  // === Section ===
  section: {gap: 16},
  sectionTitle: {
    fontFamily: fonts.medium,
    fontSize: 17,
    lineHeight: 26,
    fontWeight: '500',
    color: SECTION_TITLE,
  },

  // === Grid (2 columns, gap 12) ===
  grid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 12,
  },
  gridItemWrapper: {
    width: '48.2%',
    position: 'relative',
  },
  gridButton: {
    height: 58,
    borderRadius: 16,
    borderWidth: 1,
    borderColor: OPTION_BORDER,
    backgroundColor: OPTION_BG,
    justifyContent: 'center',
    alignItems: 'center',
  },
  gridButtonActive: {
    backgroundColor: OPTION_ACTIVE_BG,
    borderColor: OPTION_ACTIVE_BORDER,
    ...badgeShadow,
  },
  gridButtonText: {
    fontFamily: fonts.medium,
    fontSize: 19,
    lineHeight: 28,
    fontWeight: '500',
    color: OPTION_TEXT,
    textAlign: 'center',
  },
  gridButtonTextActive: {
    color: OPTION_TEXT,
  },

  // === Promo badge on option ===
  promoBadge: {
    position: 'absolute',
    top: -10,
    right: -4,
    paddingHorizontal: 8,
    paddingVertical: 2,
    backgroundColor: PROMO_BADGE_BG,
    borderRadius: 8,
    zIndex: 10,
  },
  promoBadgeText: {
    fontFamily: fonts.bold,
    fontSize: 11,
    lineHeight: 16,
    fontWeight: '700',
    letterSpacing: 0.55,
    color: PROMO_BADGE_TEXT,
    textTransform: 'uppercase',
  },

  // === Promo card ===
  promoSection: {
    paddingTop: 8,
    gap: 12,
  },
  promoCard: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: 20,
    paddingVertical: 16,
    backgroundColor: PROMO_CARD_BG,
    borderRadius: 16,
    minHeight: 59,
  },
  promoCardLabel: {
    fontFamily: fonts.regular,
    fontSize: 18,
    lineHeight: 27,
    fontWeight: '400',
    color: OPTION_TEXT,
  },
  checkbox: {
    width: 24,
    height: 24,
    borderRadius: 6,
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: 'rgba(0, 0, 0, 0.06)',
    justifyContent: 'center',
    alignItems: 'center',
  },
  checkboxChecked: {
    backgroundColor: PRIMARY_DARK,
    borderColor: PRIMARY_DARK,
  },
  checkboxCheckmark: {
    fontFamily: fonts.bold,
    fontSize: 14,
    lineHeight: 16,
    fontWeight: '700',
    color: '#FFFFFF',
  },

  // === Apply button (не в Figma, но нужна для UX) ===
  applyButtonContainer: {
    paddingTop: 12,
  },
  applyButton: {
    height: 48,
    borderRadius: 9999,
    backgroundColor: '#E2CDA6',
    justifyContent: 'center',
    alignItems: 'center',
    ...badgeShadow,
  },
  applyButtonText: {
    fontFamily: fonts.bold,
    fontSize: 14,
    lineHeight: 21,
    fontWeight: '700',
    color: '#2D2926',
    textAlign: 'center',
  },
});
