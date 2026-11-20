import {StyleSheet} from 'react-native';
import {colors} from './base';

export const profileStyles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#F7F0DE',
  },
  scrollContent: {
    paddingHorizontal: 16,
    paddingTop: 40,
    paddingBottom: 90,
  },
  // Хэдер
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 16,
  },
  headerTitle: {
    fontSize: 24,
    fontWeight: '700',
    color: '#463C2C',
    letterSpacing: -0.6,
  },
  notifButton: {
    width: 40,
    height: 40,
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: '#EDE7D8',
    borderRadius: 16,
    justifyContent: 'center',
    alignItems: 'center',
    position: 'relative',
  },
  notifIcon: {
    fontSize: 16,
  },
  notifBadge: {
    position: 'absolute',
    width: 8,
    height: 8,
    right: 9,
    top: 9,
    backgroundColor: '#BA1A1A',
    borderRadius: 9999,
  },

  // Карточка пользователя
  userCard: {
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: '#EDE7D8',
    borderRadius: 24,
    padding: 20,
    marginBottom: 16,
    gap: 16,
  },
  userInfoRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  avatarBox: {
    width: 56,
    height: 56,
    backgroundColor: '#F2DFCC',
    borderRadius: 16,
    justifyContent: 'center',
    alignItems: 'center',
    marginRight: 16,
  },
  avatarText: {
    fontSize: 18,
    fontWeight: '700',
    color: '#463C2C',
  },
  userDetails: {
    flex: 1,
  },
  userName: {
    fontSize: 17,
    fontWeight: '700',
    color: '#2C261E',
    marginBottom: 2,
  },
  userPhone: {
    fontSize: 13.5,
    color: '#786E60',
  },
  editProfileBtn: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    backgroundColor: '#FBF8EE',
    borderWidth: 1,
    borderColor: '#EDE7D8',
    borderRadius: 16,
    paddingVertical: 12,
    paddingHorizontal: 16,
  },
  editProfileBtnText: {
    fontSize: 14,
    fontWeight: '600',
    color: '#373229',
  },
  arrowIcon: {
    fontSize: 12,
    color: '#988C7D',
  },

  // Секция Мои Кладовки
  sectionTitle: {
    fontSize: 15,
    fontWeight: '700',
    color: '#463C2C',
    letterSpacing: -0.375,
    marginBottom: 10,
    marginTop: 8,
  },
  rentCard: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: '#EDE7D8',
    borderRadius: 16,
    padding: 16,
    marginBottom: 10,
  },
  rentCardLeft: {
    flexDirection: 'row',
    alignItems: 'center',
    flex: 1,
  },
  rentIconBox: {
    width: 44,
    height: 44,
    backgroundColor: '#F8F5EE',
    borderWidth: 1,
    borderColor: '#EDE7D8',
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
    marginRight: 14,
  },
  rentTitle: {
    fontSize: 15,
    fontWeight: '700',
    color: '#2C261E',
  },
  rentSub: {
    fontSize: 12.5,
    color: '#786E60',
    marginTop: 1,
  },
  statusBadgeActive: {
    backgroundColor: '#F2EEE3',
    borderWidth: 1,
    borderColor: '#DED5C2',
    borderRadius: 10,
    paddingVertical: 4,
    paddingHorizontal: 10,
  },
  statusTextActive: {
    fontSize: 11.5,
    fontWeight: '600',
    color: '#4E4435',
  },
  statusBadgeExpired: {
    backgroundColor: '#FFDAD6',
    borderRadius: 10,
    paddingVertical: 4,
    paddingHorizontal: 10,
  },
  statusTextExpired: {
    fontSize: 11.5,
    fontWeight: '600',
    color: '#93000A',
  },

  // Карточка настроек (по вашей CSS-верстке)
  settingsCard: {
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: '#EDE7D8',
    borderRadius: 24,
    padding: 8,
    gap: 4,
    marginTop: 16,
    shadowColor: '#000',
    shadowOffset: {width: 0, height: 1},
    shadowOpacity: 0.05,
    shadowRadius: 2,
    elevation: 1,
  },
  settingsRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    padding: 12,
    borderRadius: 16,
  },
  settingsRowLeft: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  settingsIconBox: {
    width: 36,
    height: 36,
    backgroundColor: '#F8F5EE',
    borderWidth: 1,
    borderColor: '#EDE7D8',
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
    marginRight: 12,
  },
  settingsTextGroup: {
    flexDirection: 'column',
    alignItems: 'flex-start',
  },
  settingsTextMain: {
    fontSize: 13.5,
    fontWeight: '700',
    lineHeight: 20,
    color: '#2C261E',
  },
  settingsTextSub: {
    fontSize: 11.5,
    fontWeight: '400',
    lineHeight: 17,
    color: '#786E60',
  },

  // Кнопка Выхода
  logoutBtn: {
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: '#EDE7D8',
    borderRadius: 16,
    height: 51,
    justifyContent: 'center',
    alignItems: 'center',
    marginTop: 20,
  },
  logoutBtnText: {
    fontSize: 14,
    fontWeight: '700',
    color: '#786E60',
  },

  // Экран редактирования
  backButton: {
    marginBottom: 12,
  },
  backButtonText: {
    fontSize: 15,
    fontWeight: '600',
    color: colors.textMain,
  },
  editFormCard: {
    gap: 16,
    marginTop: 10,
  },
});
