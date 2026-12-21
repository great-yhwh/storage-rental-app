import {StyleSheet} from 'react-native';

import {cardShadow, colors, fonts} from './base';

export const loginStyles = StyleSheet.create({
  container: {
    flexGrow: 1,
    backgroundColor: colors.bgMainContainer,
    paddingBottom: 40,
  },

  // Верхняя полоса с заголовком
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
    paddingHorizontal: 20,
    paddingBottom: 20,
    gap: 6,
  },
  heading1: {
    fontFamily: fonts.bold,
    fontSize: 24,
    fontWeight: '700',
    lineHeight: 32,
    letterSpacing: -0.6,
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
    paddingBottom: 8,
  },
  formCard: {
    backgroundColor: colors.bgCard,
    borderRadius: 32,
    padding: 20,
    gap: 16,
    ...cardShadow,
  },

  // Группа инпутов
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
  passwordInputContainer: {
    position: 'relative',
    paddingRight: 44,
  },
  eyeButton: {
    position: 'absolute',
    right: 14,
    height: '100%',
    justifyContent: 'center',
    alignItems: 'center',
    paddingHorizontal: 4,
  },
  eyeText: {
    fontSize: 16,
  },

  // Забыли пароль
  forgotPasswordWrapper: {
    alignSelf: 'flex-end',
    paddingTop: 4,
  },
  forgotPasswordText: {
    fontFamily: fonts.semiBold,
    fontSize: 12,
    fontWeight: '600',
    lineHeight: 16,
    letterSpacing: 0.48,
    textTransform: 'uppercase',
    color: colors.textMuted,
  },

  // Кнопка
  submitButtonWrapper: {
    paddingTop: 8,
  },

  // Футер
  footerRow: {
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    paddingVertical: 24,
    gap: 6,
  },
  footerText: {
    fontFamily: fonts.regular,
    fontSize: 14,
    lineHeight: 20,
    color: colors.textMuted,
  },
  registerLink: {
    fontFamily: fonts.semiBold,
    fontSize: 16,
    fontWeight: '600',
    lineHeight: 22,
    color: colors.textMain,
  },
});
