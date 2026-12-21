import {StyleSheet} from 'react-native';

import {cardShadow, colors, fonts} from './base';

export const registerStyles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.bgMainContainer,
  },
  scrollContent: {
    flexGrow: 1,
    paddingBottom: 40,
  },

  // Верхняя полоса с логотипом/названием
  headerContainer: {
    height: 76,
    paddingTop: 16,
    paddingHorizontal: 16,
    paddingBottom: 20,
    justifyContent: 'center',
    alignItems: 'center',
  },
  headerTitle: {
    fontFamily: fonts.bold,
    fontSize: 24,
    fontWeight: '700',
    lineHeight: 32,
    letterSpacing: -0.6,
    color: colors.textMain,
    textAlign: 'center',
  },

  // Блок заголовка экрана
  titleBlock: {
    paddingHorizontal: 16,
    paddingBottom: 20,
    gap: 4,
  },
  heading1: {
    fontFamily: fonts.bold,
    fontSize: 24,
    fontWeight: '700',
    lineHeight: 32,
    color: colors.textMain,
  },
  subtitle: {
    fontFamily: fonts.regular,
    fontSize: 14,
    lineHeight: 20,
    color: colors.textMuted,
  },

  // Контейнер карточки
  cardWrapper: {
    paddingHorizontal: 16,
    paddingBottom: 24,
  },
  formCard: {
    backgroundColor: colors.bgCard,
    borderRadius: 32,
    padding: 20,
    gap: 16,
    ...cardShadow,
  },

  // Группа инпута
  fieldGroup: {
    gap: 6,
  },
  phonePrefixWrapper: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingRight: 10,
    marginRight: 10,
    borderRightWidth: 1,
    borderRightColor: 'rgba(235, 230, 220, 0.5)',
    height: 22,
    gap: 6,
  },
  flagText: {
    fontSize: 17,
    lineHeight: 17,
  },
  codeText: {
    fontFamily: fonts.semiBold,
    fontSize: 16,
    fontWeight: '600',
    lineHeight: 22,
    color: colors.textMain,
  },
  input: {
    flex: 1,
    fontFamily: fonts.semiBold,
    fontSize: 16,
    fontWeight: '600',
    color: colors.textMain,
    paddingVertical: 0,
    height: '100%',
  },
  eyeButton: {
    paddingHorizontal: 8,
    paddingVertical: 6,
  },
  eyeText: {
    fontSize: 16,
  },

  // Подсказка под паролем
  helperRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    paddingTop: 2,
  },
  helperBullet: {
    width: 6,
    height: 6,
    borderRadius: 3,
    backgroundColor: colors.textMuted,
  },
  helperText: {
    fontFamily: fonts.regular,
    fontSize: 13,
    lineHeight: 18,
    color: colors.textMuted,
  },

  // Оферта и чекбокс
  termsContainer: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: 12,
    paddingTop: 4,
  },
  checkbox: {
    width: 14,
    height: 14,
    borderRadius: 3,
    borderWidth: 1.2,
    borderColor: colors.primary,
    marginTop: 3,
    justifyContent: 'center',
    alignItems: 'center',
    backgroundColor: 'transparent',
  },
  checkboxChecked: {
    backgroundColor: colors.primary,
  },
  checkboxCheckmark: {
    color: '#FFF',
    fontSize: 9,
    fontWeight: 'bold',
  },
  termsText: {
    flex: 1,
    fontFamily: fonts.regular,
    fontSize: 13,
    lineHeight: 18,
    color: colors.textMuted,
  },

  // Кнопка отправки формы
  submitButtonWrapper: {
    paddingTop: 8,
  },

  // Футер
  footerRow: {
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    gap: 6,
    paddingVertical: 8,
  },
  footerText: {
    fontFamily: fonts.regular,
    fontSize: 14,
    lineHeight: 20,
    color: colors.textMuted,
  },
  linkText: {
    fontFamily: fonts.semiBold,
    fontSize: 14,
    lineHeight: 18,
    fontWeight: '600',
    color: colors.textMain,
    textDecorationLine: 'underline',
  },
});
