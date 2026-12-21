import {StyleSheet} from 'react-native';

import {badgeShadow, cardShadow, colors, fonts} from './base';

export const bookingsStyles = StyleSheet.create({
  // Главный контейнер экрана
  container: {
    flex: 1,
    backgroundColor: colors.bgMainContainer, // #F7F0DE
  },
  scrollContent: {
    paddingBottom: 112, // отступ под BottomNav
  },

  // Шапка (Header)
  header: {
    paddingTop: 40,
    paddingHorizontal: 20,
    paddingBottom: 12,
  },
  headerTitleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    height: 32,
  },
  headerIconPlaceholder: {
    width: 24,
    height: 24,
    marginRight: 10,
    justifyContent: 'center',
    alignItems: 'center',
  },
  headerIconEmoji: {
    fontSize: 20,
  },
  headerTitle: {
    fontFamily: fonts.bold,
    fontSize: 24,
    fontWeight: '700',
    lineHeight: 32,
    letterSpacing: -0.6,
    color: colors.textHeader, // #463C2C
  },

  // Секция заголовка и табов
  mainSection: {
    paddingHorizontal: 16,
    paddingTop: 8,
    gap: 16,
  },
  screenTitle: {
    fontFamily: fonts.bold,
    fontSize: 24,
    fontWeight: '700',
    lineHeight: 33,
    letterSpacing: -0.55,
    color: '#373229',
    paddingHorizontal: 4,
  },

  // Слайдер / Переключатель вкладок
  tabsContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#EDE6D8',
    borderRadius: 16,
    padding: 4,
    gap: 4,
    height: 45,
  },
  tabButton: {
    flex: 1,
    height: 37,
    justifyContent: 'center',
    alignItems: 'center',
    borderRadius: 12,
  },
  tabButtonActive: {
    backgroundColor: '#FFFFFF',
    ...badgeShadow,
  },
  tabText: {
    fontFamily: fonts.medium,
    fontSize: 13.5,
    fontWeight: '500',
    lineHeight: 20,
    color: '#786E60',
    textAlign: 'center',
  },
  tabTextActive: {
    fontFamily: fonts.bold,
    fontSize: 13.5,
    fontWeight: '700',
    color: '#2C261E',
  },

  // Список карточек
  cardsList: {
    marginTop: 8,
    gap: 20,
  },

  // ----------------------------------------
  // КАРТОЧКА АКТИВНОЙ БРОНИ
  // ----------------------------------------
  activeCard: {
    backgroundColor: colors.bgCard, // #FFFFFF
    borderRadius: 28,
    borderWidth: 1,
    borderColor: '#EDE7D8',
    overflow: 'hidden',
    ...cardShadow,
  },
  cardImageContainer: {
    width: '100%',
    height: 192,
    backgroundColor: '#E5E5E5',
    position: 'relative',
    justifyContent: 'center',
    alignItems: 'center',
  },
  cardImageEmoji: {
    fontSize: 44,
  },
  // Плашка статуса (Оплачено / Истекает)
  statusBadge: {
    position: 'absolute',
    top: 14,
    left: 14,
    height: 38,
    paddingHorizontal: 14,
    paddingVertical: 8,
    backgroundColor: 'rgba(248, 245, 238, 0.95)',
    borderWidth: 1,
    borderColor: '#DED5C2',
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
    ...badgeShadow,
  },
  statusBadgeTextNormal: {
    fontFamily: fonts.semiBold,
    fontSize: 12.5,
    fontWeight: '600',
    lineHeight: 19,
    color: '#4E4435',
  },
  statusBadgeTextWarning: {
    fontFamily: fonts.semiBold,
    fontSize: 12.5,
    fontWeight: '600',
    lineHeight: 19,
    color: '#8B4F17',
  },

  // Тело карточки
  activeCardBody: {
    paddingHorizontal: 20,
    paddingTop: 16,
    paddingBottom: 20,
    gap: 16,
  },
  cardHeaderRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-start',
  },
  addressCol: {
    flex: 1,
    gap: 4,
    marginRight: 8,
  },
  cardStreetTitle: {
    fontFamily: fonts.extraBold,
    fontSize: 20,
    fontWeight: '800',
    lineHeight: 28,
    color: '#2C261E',
  },
  unitInfoRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  unitIconPlaceholder: {
    width: 14,
    height: 14,
    marginRight: 6,
    justifyContent: 'center',
    alignItems: 'center',
  },
  unitText: {
    fontFamily: fonts.medium,
    fontSize: 13.5,
    fontWeight: '500',
    lineHeight: 20,
    color: '#5C5344',
  },

  // Цена
  priceCol: {
    alignItems: 'flex-end',
    gap: 2,
  },
  priceValue: {
    fontFamily: fonts.extraBold,
    fontSize: 19,
    fontWeight: '800',
    lineHeight: 28,
    color: colors.textPrice, // #6B5B3E
  },
  pricePeriod: {
    fontFamily: fonts.medium,
    fontSize: 11,
    fontWeight: '500',
    lineHeight: 11,
    color: '#786E60',
  },

  // Срок действия аренды
  validityRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    borderTopWidth: 1,
    borderTopColor: '#F2EBE0',
    paddingTop: 12,
  },
  validityLabel: {
    fontFamily: fonts.regular,
    fontSize: 12.5,
    fontWeight: '400',
    lineHeight: 19,
    color: '#706657',
  },
  validityValueNormal: {
    fontFamily: fonts.bold,
    fontSize: 12.5,
    fontWeight: '700',
    lineHeight: 19,
    color: '#2D281F',
  },
  validityValueExpiring: {
    fontFamily: fonts.bold,
    fontSize: 12.5,
    fontWeight: '700',
    lineHeight: 19,
    color: '#B54728',
  },

  // Основная кнопка действия (Открыть замок)
  actionButton: {
    height: 50,
    backgroundColor: '#E8D7B7',
    borderRadius: 16,
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    paddingHorizontal: 16,
    gap: 8,
    ...badgeShadow,
  },
  actionButtonText: {
    fontFamily: fonts.bold,
    fontSize: 14.5,
    fontWeight: '700',
    lineHeight: 22,
    color: '#3E3424',
    textAlign: 'center',
  },

  // ----------------------------------------
  // КАРТОЧКА ИСТОРИИ
  // ----------------------------------------
  historyCard: {
    backgroundColor: colors.bgCard, // #FFFFFF
    borderRadius: 24,
    borderWidth: 1,
    borderColor: '#EBE6DC',
    overflow: 'hidden',
    ...cardShadow,
  },
  historyCardBody: {
    padding: 20,
    gap: 16,
  },
  historyStreetTitle: {
    fontFamily: fonts.bold,
    fontSize: 18,
    fontWeight: '700',
    lineHeight: 27,
    color: '#2D2926',
  },
  historyUnitText: {
    fontFamily: fonts.medium,
    fontSize: 13,
    fontWeight: '500',
    lineHeight: 20,
    color: '#7A746B',
  },

  // Информационный блок периода аренды
  periodBox: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    backgroundColor: '#F7F3E8',
    borderRadius: 16,
    paddingHorizontal: 16,
    paddingVertical: 12,
    height: 44,
  },
  periodLabelRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  periodLabel: {
    fontFamily: fonts.regular,
    fontSize: 13,
    fontWeight: '400',
    lineHeight: 20,
    color: '#4C463C',
  },
  periodValue: {
    fontFamily: fonts.semiBold,
    fontSize: 13,
    fontWeight: '600',
    lineHeight: 20,
    color: '#2D2926',
  },

  // ----------------------------------------
  // КНОПКА «ЗАБРОНИРОВАТЬ ЕЩЕ» (ВНИЗУ)
  // ----------------------------------------
  bottomButtonWrapper: {
    paddingTop: 12,
    paddingBottom: 24,
    alignItems: 'center',
  },
  bookMoreButton: {
    height: 50,
    width: '100%',
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: '#DED5C2',
    borderRadius: 16,
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    gap: 8,
    ...badgeShadow,
  },
  bookMoreButtonText: {
    fontFamily: fonts.bold,
    fontSize: 14,
    fontWeight: '700',
    lineHeight: 21,
    color: '#3E3424',
    textAlign: 'center',
  },

  // Пустое состояние
  emptyContainer: {
    paddingVertical: 48,
    alignItems: 'center',
    justifyContent: 'center',
  },
  emptyText: {
    fontFamily: fonts.regular,
    fontSize: 14,
    color: colors.textMuted,
    textAlign: 'center',
  },
});
