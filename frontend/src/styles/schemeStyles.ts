import {StyleSheet} from 'react-native';

import {badgeShadow, cardShadow, colors, fonts} from './base';

const SCHEME_BG = '#FBF8EE';
const UNIT_BORDER = '#EBE6DC';
const CORRIDOR_BG = '#ECE8DD';
const CORRIDOR_BORDER = '#DFD7C8';
const FILTER_BORDER = '#D6CCB8';
const FILTER_BG = '#FDF9EE';
const ADDRESS_TEXT_COLOR = '#3C3426';
const ACCENT_BG = '#E2CDA6';
const PRIMARY_DARK = '#6C5C3D';
const CODE_COLOR = '#2D2926';
const MUTED = '#7A746B';

export const schemeStyles = StyleSheet.create({
  safeArea: {flex: 1, backgroundColor: SCHEME_BG},
  container: {flex: 1, backgroundColor: SCHEME_BG},
  scrollContent: {paddingBottom: 120},

  // === Header ===
  header: {
    paddingHorizontal: 20,
    paddingTop: 16,
    paddingBottom: 12,
    gap: 16,
  },
  titleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    height: 32,
  },
  backButton: {
    width: 28,
    height: 32,
    justifyContent: 'center',
    alignItems: 'flex-start',
    paddingRight: 4,
  },
  backIconText: {
    fontSize: 24,
    lineHeight: 28,
    color: colors.textHeader,
    fontFamily: fonts.bold,
  },
  headerTitle: {
    fontFamily: fonts.bold,
    fontSize: 24,
    lineHeight: 32,
    fontWeight: '700',
    letterSpacing: -0.6,
    color: colors.textHeader,
    marginLeft: 10,
    flex: 1,
  },
  searchRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    height: 50,
  },
  addressInputContainer: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    height: 50,
    backgroundColor: FILTER_BG,
    borderRadius: 16,
    paddingLeft: 14,
    paddingRight: 12,
    borderWidth: 1,
    borderColor: FILTER_BORDER,
  },
  addressPinIcon: {
    fontSize: 14,
    marginRight: 8,
    color: PRIMARY_DARK,
  },
  addressText: {
    fontFamily: fonts.semiBold,
    fontSize: 14.5,
    lineHeight: 24,
    fontWeight: '600',
    color: ADDRESS_TEXT_COLOR,
    flex: 1,
  },

  // === Filter button ===
  filterButton: {
    flexDirection: 'row',
    alignItems: 'center',
    height: 46,
    paddingHorizontal: 14,
    gap: 6,
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    borderWidth: 1,
    borderColor: FILTER_BORDER,
  },
  filterButtonActive: {
    backgroundColor: FILTER_BG,
    borderColor: PRIMARY_DARK,
  },
  filterIconText: {
    fontSize: 12,
    color: PRIMARY_DARK,
  },
  filterBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: '#F2EEE3',
    borderRadius: 9999,
    paddingHorizontal: 6,
    paddingVertical: 2,
    minWidth: 20,
    height: 20,
  },
  filterBadgeActive: {
    backgroundColor: PRIMARY_DARK,
    minWidth: 20,
    height: 16,
    paddingHorizontal: 6,
  },
  filterBadgeText: {
    fontFamily: fonts.bold,
    fontSize: 12,
    lineHeight: 15,
    fontWeight: '700',
    color: PRIMARY_DARK,
  },
  filterBadgeTextActive: {
    fontSize: 12,
    lineHeight: 12,
    color: '#FFFFFF',
  },

  // === Filter chips (applied) ===
  filterChipsScroll: {
    marginTop: 4,
    maxHeight: 40,
  },
  filterChipsContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 20,
    paddingVertical: 2,
    gap: 8,
  },
  chipArea: {
    flexDirection: 'row',
    alignItems: 'center',
    height: 32,
    backgroundColor: ACCENT_BG,
    borderRadius: 9999,
    paddingLeft: 12,
    paddingRight: 10,
    gap: 6,
  },
  chipAreaText: {
    fontFamily: fonts.semiBold,
    fontSize: 12.5,
    lineHeight: 19,
    fontWeight: '600',
    color: ADDRESS_TEXT_COLOR,
  },
  chipCloseIcon: {
    fontSize: 10,
    color: ADDRESS_TEXT_COLOR,
    opacity: 0.75,
  },
  chipPromo: {
    flexDirection: 'row',
    alignItems: 'center',
    height: 32,
    backgroundColor: PRIMARY_DARK,
    borderRadius: 9999,
    paddingLeft: 12,
    paddingRight: 10,
    gap: 6,
  },
  chipPromoText: {
    fontFamily: fonts.semiBold,
    fontSize: 12.5,
    lineHeight: 19,
    fontWeight: '600',
    color: '#FFFFFF',
  },
  chipCloseIconWhite: {
    fontSize: 10,
    color: '#FFFFFF',
    opacity: 0.8,
  },

  // === States (loading / error / empty) ===
  stateContainer: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    paddingVertical: 40,
  },
  loadingText: {
    fontFamily: fonts.medium,
    fontSize: 14,
    color: MUTED,
    marginTop: 12,
  },
  errorContainer: {padding: 20, alignItems: 'center'},
  errorText: {
    fontFamily: fonts.medium,
    fontSize: 14,
    color: colors.error,
    textAlign: 'center',
    marginBottom: 12,
  },
  retryButton: {
    paddingHorizontal: 16,
    paddingVertical: 8,
    backgroundColor: colors.bgButtonPrimary,
    borderRadius: 12,
  },
  retryButtonText: {
    fontFamily: fonts.bold,
    fontSize: 13,
    color: colors.textButtonChoose,
  },
  emptyText: {
    fontFamily: fonts.medium,
    fontSize: 14,
    color: MUTED,
    textAlign: 'center',
  },

  // === Main content ===
  schemeContainer: {
    paddingHorizontal: 16,
    paddingTop: 4,
    gap: 14,
  },
  floorPlanCard: {
    backgroundColor: '#F5F1E6',
    borderRadius: 24,
    padding: 12,
    borderWidth: 1,
    borderColor: UNIT_BORDER,
  },
  planGrid: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 8,
  },
  unitColumn: {
    flex: 1,
    gap: 8,
  },

  // === Corridor ===
  corridor: {
    width: 36,
    backgroundColor: CORRIDOR_BG,
    borderRadius: 16,
    borderWidth: 1,
    borderColor: CORRIDOR_BORDER,
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingVertical: 16,
  },
  corridorCctv: {fontSize: 12},
  corridorArrow: {
    fontSize: 9,
    color: colors.arrowMuted,
  },
  corridorText: {
    fontFamily: fonts.semiBold,
    fontSize: 11,
    fontWeight: '600',
    color: MUTED,
    transform: [{rotate: '-90deg'}],
  },

  // === Unit box ===
  unitBox: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    borderWidth: 1,
    borderColor: UNIT_BORDER,
    padding: 10,
    height: 74,
    justifyContent: 'space-between',
  },
  unitBoxOccupied: {
    backgroundColor: 'rgba(236, 232, 221, 0.7)',
    borderColor: UNIT_BORDER,
    opacity: 0.8,
  },
  unitBoxSelected: {
    backgroundColor: FILTER_BG,
    borderWidth: 2,
    borderColor: PRIMARY_DARK,
    shadowColor: ACCENT_BG,
    shadowOffset: {width: 0, height: 0},
    shadowOpacity: 0.5,
    shadowRadius: 2,
    elevation: 2,
  },
  unitBoxDimmed: {
    backgroundColor: 'rgba(236, 232, 221, 0.45)',
    borderColor: 'rgba(223, 215, 200, 0.6)',
    opacity: 0.45,
  },
  unitPromoBadge: {
    position: 'absolute',
    top: -4,
    right: -2,
    minWidth: 20,
    height: 14,
    paddingHorizontal: 6,
    borderRadius: 9999,
    backgroundColor: PRIMARY_DARK,
    justifyContent: 'center',
    alignItems: 'center',
    zIndex: 10,
  },
  unitPromoBadgeText: {
    fontFamily: fonts.bold,
    fontSize: 9,
    lineHeight: 14,
    fontWeight: '700',
    color: '#FFFFFF',
    textTransform: 'uppercase',
  },
  unitHeaderRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  unitCodeText: {
    fontFamily: fonts.bold,
    fontSize: 14,
    lineHeight: 21,
    fontWeight: '700',
    color: CODE_COLOR,
  },
  unitCodeOccupied: {
    color: MUTED,
    textDecorationLine: 'line-through',
  },
  unitCodeDimmed: {
    color: MUTED,
    fontWeight: '500',
  },
  unitLockIcon: {fontSize: 11},
  unitFooterRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'baseline',
    paddingTop: 4,
  },
  unitAreaText: {
    fontFamily: fonts.regular,
    fontSize: 11.5,
    lineHeight: 17,
    fontWeight: '400',
    color: MUTED,
  },
  unitPriceText: {
    fontFamily: fonts.bold,
    fontSize: 12,
    lineHeight: 18,
    fontWeight: '700',
    color: CODE_COLOR,
  },
  unitPriceOccupied: {
    fontFamily: fonts.medium,
    fontSize: 11,
    lineHeight: 16,
    fontWeight: '500',
    color: MUTED,
  },
  unitPriceSelected: {color: PRIMARY_DARK},
  unitPriceDimmed: {
    fontWeight: '400',
    color: MUTED,
  },

  // === Selected unit card (UnitDetailsCard) ===
  selectedCard: {
    backgroundColor: '#FFFFFF',
    borderRadius: 24,
    borderWidth: 1,
    borderColor: UNIT_BORDER,
    padding: 16,
    gap: 12,
    ...cardShadow,
  },
  cardTopRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: 9,
  },
  cardLeftGroup: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    flexShrink: 1,
  },
  cardAreaSquare: {
    width: 56,
    height: 56,
    borderRadius: 16,
    backgroundColor: ACCENT_BG,
    justifyContent: 'center',
    alignItems: 'center',
  },
  cardAreaSquareText: {
    fontFamily: fonts.bold,
    fontSize: 17,
    lineHeight: 26,
    fontWeight: '700',
    color: CODE_COLOR,
  },
  cardTitleColumn: {
    justifyContent: 'center',
    gap: 4,
    flexShrink: 1,
  },
  cardCodeRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  cardCodeText: {
    fontFamily: fonts.bold,
    fontSize: 17,
    lineHeight: 26,
    fontWeight: '700',
    color: CODE_COLOR,
  },
  cardPromoTag: {
    backgroundColor: PRIMARY_DARK,
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: 9999,
  },
  cardPromoTagText: {
    fontFamily: fonts.bold,
    fontSize: 10,
    lineHeight: 15,
    fontWeight: '700',
    letterSpacing: 0.25,
    color: '#FFFFFF',
    textTransform: 'uppercase',
  },
  cardAddressRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingTop: 2,
  },
  cardAddressPin: {
    fontSize: 11,
    color: PRIMARY_DARK,
    marginRight: 6,
  },
  cardAddressText: {
    fontFamily: fonts.medium,
    fontSize: 12,
    lineHeight: 22,
    fontWeight: '500',
    color: '#4B4337',
    flexShrink: 1,
  },
  cardPriceColumn: {alignItems: 'flex-end'},
  cardPriceValue: {
    fontFamily: fonts.extraBold,
    fontSize: 20,
    lineHeight: 28,
    fontWeight: '800',
    color: colors.textPrice,
    textAlign: 'right',
  },
  cardPricePeriod: {
    fontFamily: fonts.regular,
    fontSize: 11.5,
    lineHeight: 17,
    fontWeight: '400',
    color: MUTED,
    textAlign: 'right',
  },
  bookButton: {
    height: 48,
    backgroundColor: ACCENT_BG,
    borderRadius: 9999,
    justifyContent: 'center',
    alignItems: 'center',
    ...badgeShadow,
  },
  bookButtonText: {
    fontFamily: fonts.bold,
    fontSize: 14,
    lineHeight: 21,
    fontWeight: '700',
    color: CODE_COLOR,
  },
  securityBanner: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 14,
    paddingVertical: 10,
    gap: 10,
    minHeight: 52,
    backgroundColor: 'rgba(236, 232, 221, 0.7)',
    borderWidth: 1,
    borderColor: 'rgba(223, 215, 200, 0.6)',
    borderRadius: 16,
  },
  securityIconText: {
    fontSize: 14,
    color: PRIMARY_DARK,
  },
  securityText: {
    flex: 1,
    fontFamily: fonts.regular,
    fontSize: 12,
    lineHeight: 15,
    fontWeight: '400',
    color: '#4C463C',
  },
});
