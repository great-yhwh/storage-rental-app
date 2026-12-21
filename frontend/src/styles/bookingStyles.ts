import {Dimensions, StyleSheet} from 'react-native';

import {fonts} from './base';

const {width: SCREEN_WIDTH} = Dimensions.get('window');

const GALLERY_IMAGE_WIDTH = 304;
const GALLERY_IMAGE_GAP = 8;
export const GALLERY_SNAP_INTERVAL = GALLERY_IMAGE_WIDTH + GALLERY_IMAGE_GAP;
export {GALLERY_IMAGE_WIDTH};

// === Figma palette ===
const BG = '#FBF8EE';
const CARD_BG = '#FFFFFF';
const CARD_BORDER = '#EBE6DC';
const TEXT_PRIMARY = '#2D2926';
const TEXT_HEADER = '#463C2C';
const TEXT_MUTED = '#7A746B';
const TEXT_TITLE = '#191C1E';
const TEXT_ADDRESS = '#414751';
const PRIMARY = '#6C5C3D';
const PRIMARY_ACCENT = '#E2CDA6';
const BORDER_NEUTRAL = '#D8CFBE';
const BORDER_DURATION = '#717783';
const DISCOUNT_GREEN = '#00732A';
const PRICE_COLOR = '#6B5B3E';
const INPUT_BG = '#FDF9EE';
const PLACEHOLDER_BG = '#E0E3E6';

export const bookingStyles = StyleSheet.create({
  safeArea: {flex: 1, backgroundColor: BG},
  container: {flex: 1, backgroundColor: BG},

  // === Header ===
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    height: 56,
    paddingHorizontal: 16,
    backgroundColor: BG,
  },
  backButton: {
    width: 32,
    height: 32,
    justifyContent: 'center',
    alignItems: 'center',
  },
  backIconText: {
    fontSize: 22,
    lineHeight: 26,
    color: TEXT_HEADER,
    fontFamily: fonts.bold,
  },
  headerTitle: {
    fontFamily: fonts.bold,
    fontSize: 20,
    lineHeight: 28,
    fontWeight: '700',
    letterSpacing: -0.6,
    color: TEXT_HEADER,
    marginLeft: 16,
  },

  scrollContent: {
    paddingBottom: 128,
  },

  // === Gallery ===
  galleryContainer: {
    height: 400,
    position: 'relative',
  },
  galleryScroll: {},
  galleryScrollContent: {
    gap: GALLERY_IMAGE_GAP,
  },
  galleryImageWrapper: {
    width: GALLERY_IMAGE_WIDTH,
    height: 400,
    borderRadius: 24,
    overflow: 'hidden',
    backgroundColor: PLACEHOLDER_BG,
    shadowColor: '#000',
    shadowOffset: {width: 0, height: 4},
    shadowOpacity: 0.05,
    shadowRadius: 20,
    elevation: 2,
  },
  galleryImage: {
    width: '100%',
    height: '100%',
    resizeMode: 'cover',
  },
  paginationOverlay: {
    position: 'absolute',
    bottom: 24,
    alignSelf: 'center',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 9999,
    backgroundColor: 'rgba(0, 0, 0, 0.2)',
  },
  paginationDot: {
    width: 8,
    height: 8,
    borderRadius: 4,
    backgroundColor: 'rgba(255, 255, 255, 0.5)',
  },
  paginationDotActive: {
    backgroundColor: '#FFFFFF',
  },

  // === Main content ===
  formContainer: {
    paddingHorizontal: 16,
    paddingTop: 40,
    gap: 40,
  },

  // === Room details header (no card) ===
  detailsHeader: {
    gap: 8,
  },
  unitTitle: {
    fontFamily: fonts.bold,
    fontSize: 26,
    lineHeight: 32,
    fontWeight: '700',
    color: TEXT_TITLE,
  },
  addressRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    height: 24,
  },
  addressIcon: {
    fontSize: 11,
    color: TEXT_ADDRESS,
  },
  addressText: {
    fontFamily: fonts.regular,
    fontSize: 16,
    lineHeight: 24,
    fontWeight: '400',
    color: TEXT_ADDRESS,
  },

  // === Cards (duration / payment / pricing) ===
  cardSection: {
    backgroundColor: CARD_BG,
    borderRadius: 24,
    padding: 24,
    gap: 16,
    borderWidth: 1,
    borderColor: CARD_BORDER,
    shadowColor: '#000',
    shadowOffset: {width: 0, height: 4},
    shadowOpacity: 0.05,
    shadowRadius: 20,
    elevation: 2,
  },
  sectionTitle: {
    fontFamily: fonts.medium,
    fontSize: 20,
    lineHeight: 24,
    fontWeight: '500',
    color: TEXT_PRIMARY,
  },

  // === Duration grid ===
  durationGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 12,
  },
  durationItemWrapper: {
    width: '48%',
    position: 'relative',
  },
  durationButton: {
    width: '100%',
    height: 74,
    borderRadius: 16,
    borderWidth: 1,
    borderColor: BORDER_DURATION,
    backgroundColor: 'transparent',
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: 16,
  },
  durationButtonActive: {
    height: 76,
    backgroundColor: PRIMARY_ACCENT,
    borderWidth: 2,
    borderColor: PRIMARY,
    shadowColor: '#000',
    shadowOffset: {width: 0, height: 8},
    shadowOpacity: 0.08,
    shadowRadius: 30,
    elevation: 4,
  },
  durationNumber: {
    fontFamily: fonts.bold,
    fontSize: 16,
    lineHeight: 24,
    fontWeight: '700',
    color: TEXT_TITLE,
    textAlign: 'center',
  },
  durationNumberActive: {
    color: TEXT_PRIMARY,
  },
  durationLabel: {
    fontFamily: fonts.medium,
    fontSize: 14,
    lineHeight: 16,
    fontWeight: '500',
    color: TEXT_TITLE,
    opacity: 0.7,
    textAlign: 'center',
  },
  durationLabelActive: {
    color: TEXT_PRIMARY,
  },
  discountBadge: {
    position: 'absolute',
    top: -7,
    right: -3,
    paddingHorizontal: 8,
    paddingVertical: 2,
    backgroundColor: PRIMARY,
    borderRadius: 9999,
    zIndex: 10,
  },
  discountBadgeText: {
    fontFamily: fonts.bold,
    fontSize: 10,
    lineHeight: 15,
    fontWeight: '700',
    color: '#FFFFFF',
    textAlign: 'center',
  },

  // === Payment method ===
  paymentOptionsContainer: {
    gap: 12,
  },
  paymentCard: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: 16,
    gap: 12,
    minHeight: 74,
    backgroundColor: CARD_BG,
    borderWidth: 1,
    borderColor: BORDER_NEUTRAL,
    borderRadius: 16,
  },
  paymentCardSelected: {
    backgroundColor: INPUT_BG,
    borderColor: PRIMARY,
  },
  radioOuter: {
    width: 24,
    height: 24,
    borderRadius: 12,
    borderWidth: 2,
    borderColor: BORDER_NEUTRAL,
    justifyContent: 'center',
    alignItems: 'center',
  },
  radioOuterSelected: {
    backgroundColor: PRIMARY,
    borderColor: PRIMARY,
  },
  radioInner: {
    width: 10,
    height: 10,
    borderRadius: 5,
    backgroundColor: '#FFFFFF',
  },
  paymentInfo: {
    flex: 1,
  },
  paymentTitle: {
    fontFamily: fonts.semiBold,
    fontSize: 16,
    lineHeight: 24,
    fontWeight: '600',
    color: TEXT_PRIMARY,
  },
  paymentSubtitle: {
    fontFamily: fonts.medium,
    fontSize: 12,
    lineHeight: 16,
    fontWeight: '500',
    color: TEXT_MUTED,
  },

  // === Pricing summary ===
  pricingCard: {
    backgroundColor: CARD_BG,
    borderRadius: 24,
    padding: 24,
    gap: 16,
    borderWidth: 1,
    borderColor: CARD_BORDER,
    shadowColor: '#000',
    shadowOffset: {width: 0, height: 8},
    shadowOpacity: 0.08,
    shadowRadius: 30,
    elevation: 4,
  },
  summaryRows: {
    gap: 16,
  },
  summaryRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  summaryRowLabel: {
    fontFamily: fonts.regular,
    fontSize: 16,
    lineHeight: 24,
    fontWeight: '400',
    color: TEXT_PRIMARY,
  },
  summaryRowValue: {
    fontFamily: fonts.regular,
    fontSize: 16,
    lineHeight: 24,
    fontWeight: '400',
    color: TEXT_PRIMARY,
  },
  discountLabel: {
    color: DISCOUNT_GREEN,
  },
  discountValue: {
    fontFamily: fonts.regular,
    fontSize: 16,
    lineHeight: 24,
    fontWeight: '400',
    color: DISCOUNT_GREEN,
  },
  totalRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-end',
    paddingTop: 16,
    borderTopWidth: 1,
    borderTopColor: '#F2EBE0',
    marginTop: 16,
  },
  totalLabelBlock: {},
  totalPrefix: {
    fontFamily: fonts.medium,
    fontSize: 12,
    lineHeight: 16,
    fontWeight: '500',
    letterSpacing: 0.6,
    textTransform: 'uppercase',
    color: TEXT_PRIMARY,
  },
  totalAmountText: {
    fontFamily: fonts.extraBold,
    fontSize: 20,
    lineHeight: 28,
    fontWeight: '800',
    color: PRICE_COLOR,
  },
  totalPeriodText: {
    fontFamily: fonts.regular,
    fontSize: 12,
    lineHeight: 16,
    fontWeight: '400',
    color: TEXT_PRIMARY,
    textAlign: 'right',
  },

  // === Submit + disclaimer ===
  submitButton: {
    height: 48,
    backgroundColor: PRIMARY_ACCENT,
    borderRadius: 16,
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    gap: 8,
    shadowColor: '#000',
    shadowOffset: {width: 0, height: 10},
    shadowOpacity: 0.1,
    shadowRadius: 15,
    elevation: 4,
  },
  submitButtonDisabled: {
    opacity: 0.5,
  },
  submitButtonIcon: {
    fontSize: 16,
  },
  submitButtonText: {
    fontFamily: fonts.bold,
    fontSize: 14,
    lineHeight: 21,
    fontWeight: '700',
    color: TEXT_PRIMARY,
  },
  disclaimerText: {
    fontFamily: fonts.medium,
    fontSize: 12,
    lineHeight: 16,
    fontWeight: '500',
    color: TEXT_MUTED,
    textAlign: 'center',
  },

  // Утилитарный — вдруг пригодится в других местах
  _screenWidth: {width: SCREEN_WIDTH},
});
