import React, {useEffect, useMemo, useState} from 'react';
import {
  Alert,
  Dimensions,
  Image,
  Modal,
  NativeScrollEvent,
  NativeSyntheticEvent,
  Platform,
  SafeAreaView,
  ScrollView,
  StatusBar,
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
} from 'react-native';

import type {NativeStackScreenProps} from '@react-navigation/native-stack';

import {ChevronIcon, HomeScreenGeoIcon, ShoppingCartIcon} from '../assets/icons';
import BottomNav from '../components/BottomNav';
import PaymentModal from '../components/PaymentModal';
import type {RootStackParamList} from '../navigation/AppNavigator';
import {createBookingRequest, getFullImageUrl, getStorageUnit} from '../services/api';
import {GALLERY_SNAP_INTERVAL, bookingStyles, fonts} from '../styles';

const {width: SCREEN_WIDTH} = Dimensions.get('window');

type Props = NativeStackScreenProps<RootStackParamList, 'Booking'>;

const DURATION_OPTIONS = [
  {months: 1, label: 'месяц', discountPercent: 0},
  {months: 3, label: 'месяца', discountPercent: 5},
  {months: 6, label: 'месяцев', discountPercent: 10},
  {months: 12, label: 'месяцев', discountPercent: 20},
];

const FALLBACK_IMAGES = [
  'https://images.unsplash.com/photo-1586528116311-ad8dd3c8310d?auto=format&fit=crop&w=800&q=80',
  'https://images.unsplash.com/photo-1600585154340-be6161a56a0c?auto=format&fit=crop&w=800&q=80',
  'https://images.unsplash.com/photo-1595246140625-573b715d11dc?auto=format&fit=crop&w=800&q=80',
];

export default function BookingScreen({navigation, route}: Props) {
  const {unit: initialUnit, address} = route.params;

  // Локальное состояние бокса (если в роуте не было media, подгрузим с бэкенда)
  const [currentUnit, setCurrentUnit] = useState<any>(initialUnit);

  useEffect(() => {
    if (initialUnit?.id && (!initialUnit.media || initialUnit.media.length === 0)) {
      getStorageUnit(Number(initialUnit.id))
        .then(fullUnit => {
          setCurrentUnit((prev: any) => ({...prev, ...fullUnit}));
        })
        .catch(() => {
          // Если не удалось загрузить — остаёмся на переданных данных
        });
    }
  }, [initialUnit]);

  // Корректный номер бокса (в БД поле "number")
  const unitNumber = currentUnit.number || (currentUnit as any).code || `№${currentUnit.id}`;

  // Сбор списка фотографий бокса
  const galleryImages = useMemo(() => {
    const list: string[] = [];

    // 1. Фотографии конкретной кладовки (StorageUnitMedia)
    if (Array.isArray(currentUnit.media) && currentUnit.media.length > 0) {
      currentUnit.media.forEach((m: any) => {
        const rawUrl = typeof m === 'string' ? m : m?.fileUrl;
        const fullUrl = getFullImageUrl(rawUrl);
        if (fullUrl && !list.includes(fullUrl)) {
          list.push(fullUrl);
        }
      });
    }

    // 2. Если фото бокса нет, проверяем фото здания (AddressMedia)
    if (list.length === 0 && Array.isArray(currentUnit.address?.media)) {
      currentUnit.address.media.forEach((m: any) => {
        const rawUrl = typeof m === 'string' ? m : m?.fileUrl;
        const fullUrl = getFullImageUrl(rawUrl);
        if (fullUrl && !list.includes(fullUrl)) {
          list.push(fullUrl);
        }
      });
    }

    return list.length > 0 ? list : FALLBACK_IMAGES;
  }, [currentUnit]);

  const [activeImageIndex, setActiveImageIndex] = useState(0);
  const [fullScreenImage, setFullScreenImage] = useState<string | null>(null);

  const [selectedMonths, setSelectedMonths] = useState<number>(6);
  const [paymentMethod, setPaymentMethod] = useState<'UPFRONT' | 'MONTHLY'>('UPFRONT');

  const [isPaymentModalVisible, setIsPaymentModalVisible] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const baseMonthlyPrice = currentUnit.price || (currentUnit.area ? currentUnit.area * 800 : 3000);
  const currentDuration =
    DURATION_OPTIONS.find(d => d.months === selectedMonths) || DURATION_OPTIONS[0];

  const calculations = useMemo(() => {
    const rawTotal = baseMonthlyPrice * selectedMonths;
    const discountPercent = currentDuration.discountPercent;

    const discountAmount =
      paymentMethod === 'UPFRONT' && discountPercent > 0
        ? Math.round((rawTotal * discountPercent) / 100)
        : 0;

    const finalAmount = rawTotal - discountAmount;
    const monthlyShare = Math.round(finalAmount / selectedMonths);

    return {
      rawTotal,
      discountPercent,
      discountAmount,
      finalAmount,
      monthlyShare,
    };
  }, [baseMonthlyPrice, selectedMonths, currentDuration, paymentMethod]);

  const amountToPay =
    paymentMethod === 'UPFRONT' ? calculations.finalAmount : calculations.monthlyShare;

  const handleScroll = (event: NativeSyntheticEvent<NativeScrollEvent>) => {
    const offset = event.nativeEvent.contentOffset.x;
    const index = Math.round(offset / GALLERY_SNAP_INTERVAL);
    setActiveImageIndex(Math.min(Math.max(index, 0), galleryImages.length - 1));
  };

  const handleExecutePayment = async () => {
    setSubmitting(true);
    try {
      await createBookingRequest({
        unitId: Number(currentUnit.id),
        months: selectedMonths,
        paymentType: paymentMethod,
      });

      setIsPaymentModalVisible(false);

      Alert.alert(
        'Оплата прошла успешно!',
        `Бокс ${unitNumber} успешно оплачен и забронирован на ${selectedMonths} ${currentDuration.label}. Заявка передана на склад.`,
        [
          {
            text: 'К моим броням',
            onPress: () => navigation.navigate('Bookings'),
          },
        ],
      );
    } catch (err: unknown) {
      const errorMsg = err instanceof Error ? err.message : 'Не удалось провести оплату';
      Alert.alert('Ошибка оплаты', errorMsg);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <SafeAreaView style={bookingStyles.safeArea}>
      <View style={bookingStyles.container}>
        {/* Хедер */}
        <View style={bookingStyles.header}>
          <TouchableOpacity
            style={bookingStyles.backButton}
            onPress={() => navigation.goBack()}
            activeOpacity={0.7}>
            <ChevronIcon width={22} height={22} style={{transform: [{rotate: '180deg'}]}} />
          </TouchableOpacity>
          <Text style={bookingStyles.headerTitle}>Аренда кладовки</Text>
        </View>

        <ScrollView
          contentContainerStyle={bookingStyles.scrollContent}
          showsVerticalScrollIndicator={false}
          bounces={false}>
          {/* Галерея фотографий кладовки */}
          <View style={bookingStyles.galleryContainer}>
            <ScrollView
              horizontal
              showsHorizontalScrollIndicator={false}
              onScroll={handleScroll}
              scrollEventThrottle={16}
              snapToInterval={GALLERY_SNAP_INTERVAL}
              decelerationRate="fast"
              contentContainerStyle={bookingStyles.galleryScrollContent}
              style={bookingStyles.galleryScroll}>
              {galleryImages.map((imgUrl, idx) => (
                <TouchableOpacity
                  key={idx}
                  activeOpacity={0.9}
                  onPress={() => setFullScreenImage(imgUrl)}
                  style={bookingStyles.galleryImageWrapper}>
                  <Image
                    source={{uri: imgUrl}}
                    style={bookingStyles.galleryImage}
                    resizeMode="cover"
                  />
                </TouchableOpacity>
              ))}
            </ScrollView>

            {/* Бейдж счётчика фотографий (например, 1 / 3) */}
            {galleryImages.length > 1 && (
              <View style={extraStyles.counterBadge}>
                <Text style={extraStyles.counterText}>
                  {activeImageIndex + 1} / {galleryImages.length}
                </Text>
              </View>
            )}

            {/* Точки пагинации */}
            {galleryImages.length > 1 && (
              <View style={bookingStyles.paginationOverlay}>
                {galleryImages.map((_, idx) => (
                  <View
                    key={idx}
                    style={[
                      bookingStyles.paginationDot,
                      activeImageIndex === idx && bookingStyles.paginationDotActive,
                    ]}
                  />
                ))}
              </View>
            )}
          </View>

          {/* Информация о боксе */}
          <View style={bookingStyles.formContainer}>
            <View style={bookingStyles.detailsHeader}>
              <View style={extraStyles.unitTitleRow}>
                <Text style={bookingStyles.unitTitle}>Кладовка {unitNumber}</Text>
                {currentUnit.area && (
                  <View style={extraStyles.areaBadge}>
                    <Text style={extraStyles.areaBadgeText}>{currentUnit.area} м²</Text>
                  </View>
                )}
              </View>

              <View style={bookingStyles.addressRow}>
                <HomeScreenGeoIcon width={16} height={16} />
                <Text style={bookingStyles.addressText}>{address}</Text>
              </View>
            </View>

            {/* Срок аренды */}
            <View style={bookingStyles.cardSection}>
              <Text style={bookingStyles.sectionTitle}>Срок аренды</Text>
              <View style={bookingStyles.durationGrid}>
                {DURATION_OPTIONS.map(opt => {
                  const isSelected = selectedMonths === opt.months;
                  return (
                    <View key={opt.months} style={bookingStyles.durationItemWrapper}>
                      <TouchableOpacity
                        style={[
                          bookingStyles.durationButton,
                          isSelected && bookingStyles.durationButtonActive,
                        ]}
                        activeOpacity={0.8}
                        onPress={() => setSelectedMonths(opt.months)}>
                        <Text
                          style={[
                            bookingStyles.durationNumber,
                            isSelected && bookingStyles.durationNumberActive,
                          ]}>
                          {opt.months}
                        </Text>
                        <Text
                          style={[
                            bookingStyles.durationLabel,
                            isSelected && bookingStyles.durationLabelActive,
                          ]}>
                          {opt.label}
                        </Text>
                      </TouchableOpacity>

                      {opt.discountPercent > 0 && (
                        <View style={bookingStyles.discountBadge}>
                          <Text style={bookingStyles.discountBadgeText}>
                            -{opt.discountPercent}%
                          </Text>
                        </View>
                      )}
                    </View>
                  );
                })}
              </View>
            </View>

            {/* Способ оплаты */}
            <View style={bookingStyles.cardSection}>
              <Text style={bookingStyles.sectionTitle}>Способ оплаты</Text>
              <View style={bookingStyles.paymentOptionsContainer}>
                <TouchableOpacity
                  style={[
                    bookingStyles.paymentCard,
                    paymentMethod === 'UPFRONT' && bookingStyles.paymentCardSelected,
                  ]}
                  activeOpacity={0.8}
                  onPress={() => setPaymentMethod('UPFRONT')}>
                  <View
                    style={[
                      bookingStyles.radioOuter,
                      paymentMethod === 'UPFRONT' && bookingStyles.radioOuterSelected,
                    ]}>
                    {paymentMethod === 'UPFRONT' && <View style={bookingStyles.radioInner} />}
                  </View>
                  <View style={bookingStyles.paymentInfo}>
                    <Text style={bookingStyles.paymentTitle}>Сразу со скидкой</Text>
                    <Text style={bookingStyles.paymentSubtitle}>
                      Максимальная выгода одним платежом
                    </Text>
                  </View>
                </TouchableOpacity>

                <TouchableOpacity
                  style={[
                    bookingStyles.paymentCard,
                    paymentMethod === 'MONTHLY' && bookingStyles.paymentCardSelected,
                  ]}
                  activeOpacity={0.8}
                  onPress={() => setPaymentMethod('MONTHLY')}>
                  <View
                    style={[
                      bookingStyles.radioOuter,
                      paymentMethod === 'MONTHLY' && bookingStyles.radioOuterSelected,
                    ]}>
                    {paymentMethod === 'MONTHLY' && <View style={bookingStyles.radioInner} />}
                  </View>
                  <View style={bookingStyles.paymentInfo}>
                    <Text style={bookingStyles.paymentTitle}>Помесячно</Text>
                    <Text style={bookingStyles.paymentSubtitle}>
                      Оплата равными долями без скидки
                    </Text>
                  </View>
                </TouchableOpacity>
              </View>
            </View>

            {/* Итого к оплате */}
            <View style={bookingStyles.pricingCard}>
              <Text style={bookingStyles.sectionTitle}>Итого к оплате</Text>

              <View style={bookingStyles.summaryRows}>
                <View style={bookingStyles.summaryRow}>
                  <Text style={bookingStyles.summaryRowLabel}>
                    Аренда (за {selectedMonths} {currentDuration.label})
                  </Text>
                  <Text style={bookingStyles.summaryRowValue}>
                    {calculations.rawTotal.toLocaleString('ru-RU')} ₽
                  </Text>
                </View>

                {calculations.discountAmount > 0 && (
                  <View style={bookingStyles.summaryRow}>
                    <Text style={[bookingStyles.summaryRowLabel, bookingStyles.discountLabel]}>
                      Скидка за срок
                    </Text>
                    <Text style={bookingStyles.discountValue}>
                      - {calculations.discountAmount.toLocaleString('ru-RU')} ₽
                    </Text>
                  </View>
                )}

                <View style={bookingStyles.summaryRow}>
                  <Text style={bookingStyles.summaryRowLabel}>Страховка имущества</Text>
                  <Text style={bookingStyles.summaryRowValue}>0 ₽</Text>
                </View>

                <View style={bookingStyles.totalRow}>
                  <View style={bookingStyles.totalLabelBlock}>
                    <Text style={bookingStyles.totalPrefix}>ИТОГО</Text>
                    <Text style={bookingStyles.totalAmountText}>
                      {amountToPay.toLocaleString('ru-RU')} ₽
                    </Text>
                  </View>
                  <Text style={bookingStyles.totalPeriodText}>
                    {paymentMethod === 'UPFRONT' ? 'Единоразово' : 'В месяц / за 1-й мес.'}
                  </Text>
                </View>
              </View>

              <TouchableOpacity
                style={bookingStyles.submitButton}
                activeOpacity={0.85}
                onPress={() => setIsPaymentModalVisible(true)}>
                <ShoppingCartIcon width={20} height={20} style={{marginRight: 8}} />
                <Text style={bookingStyles.submitButtonText}>Забронировать</Text>
              </TouchableOpacity>

              <Text style={bookingStyles.disclaimerText}>
                Нажимая кнопку, вы соглашаетесь с условиями договора оферты
              </Text>
            </View>
          </View>
        </ScrollView>

        <BottomNav activeTab="Home" />

        {/* Полноэкранный просмотрщик фото */}
        <Modal
          visible={!!fullScreenImage}
          transparent
          animationType="fade"
          onRequestClose={() => setFullScreenImage(null)}>
          <View style={extraStyles.fullscreenOverlay}>
            <StatusBar barStyle="light-content" backgroundColor="#000000" />
            <TouchableOpacity
              style={extraStyles.closeFullscreenButton}
              onPress={() => setFullScreenImage(null)}
              activeOpacity={0.8}>
              <Text style={extraStyles.closeFullscreenText}>✕ Закрыть</Text>
            </TouchableOpacity>

            {fullScreenImage && (
              <Image
                source={{uri: fullScreenImage}}
                style={extraStyles.fullscreenImage}
                resizeMode="contain"
              />
            )}
          </View>
        </Modal>

        {/* Вынесенный компонент оплаты со свайпом вниз */}
        <PaymentModal
          visible={isPaymentModalVisible}
          onClose={() => setIsPaymentModalVisible(false)}
          unitNumber={unitNumber}
          amountToPay={amountToPay}
          submitting={submitting}
          onPay={handleExecutePayment}
        />
      </View>
    </SafeAreaView>
  );
}

const extraStyles = StyleSheet.create({
  unitTitleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 4,
  },
  areaBadge: {
    backgroundColor: '#EAE6DF',
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 6,
  },
  areaBadgeText: {
    fontFamily: fonts.semiBold,
    fontSize: 13,
    color: '#463C2C',
  },
  counterBadge: {
    position: 'absolute',
    top: 14,
    right: 18,
    backgroundColor: 'rgba(0, 0, 0, 0.55)',
    paddingHorizontal: 10,
    paddingVertical: 4,
    borderRadius: 12,
  },
  counterText: {
    fontFamily: fonts.medium,
    fontSize: 12,
    color: '#FFFFFF',
  },
  fullscreenOverlay: {
    flex: 1,
    backgroundColor: '#000000',
    justifyContent: 'center',
    alignItems: 'center',
  },
  closeFullscreenButton: {
    position: 'absolute',
    top: Platform.OS === 'ios' ? 50 : 20,
    right: 20,
    zIndex: 10,
    paddingHorizontal: 14,
    paddingVertical: 8,
    borderRadius: 20,
    backgroundColor: 'rgba(255, 255, 255, 0.25)',
  },
  closeFullscreenText: {
    color: '#FFFFFF',
    fontFamily: fonts.semiBold,
    fontSize: 14,
  },
  fullscreenImage: {
    width: SCREEN_WIDTH,
    height: '80%',
  },
});
