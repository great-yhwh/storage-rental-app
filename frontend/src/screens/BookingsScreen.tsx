import React, {useCallback, useEffect, useRef, useState} from 'react';
import {Alert, Image, ScrollView, StyleSheet, Text, TouchableOpacity, View} from 'react-native';

import {useFocusEffect, useNavigation} from '@react-navigation/native';
import type {NativeStackNavigationProp} from '@react-navigation/native-stack';

import {
  BankCardIcon,
  CheckIcon,
  HomeScreenGeoIcon,
  HomeScreenHomeIcon,
  PeriodIcon,
  PlusIcon,
} from '../assets/icons';
import {BookingCardSkeleton} from '../components/BookingCardSkeleton';
import BottomNav from '../components/BottomNav';
import type {RootStackParamList} from '../navigation/AppNavigator';
import {type MyRequest, getFullImageUrl, getMyRequests} from '../services/api';
import {wsService} from '../services/websocket';
import {bookingsStyles, colors} from '../styles';

const HISTORY_STATUS_CODES = ['COMPLETED', 'EXPIRED', 'CANCELLED', 'REJECTED', 'CLOSED'];

function formatAddress(item: MyRequest): string {
  const parts = [
    item.addressStreet,
    item.addressBlock,
    item.addressStroenie ? `стр. ${item.addressStroenie}` : null,
  ].filter(Boolean);

  if (parts.length > 0) {
    return parts.join(', ');
  }
  return item.addressCity || 'Склад';
}

function formatShortPaidUntil(createdAtStr: string): string {
  if (!createdAtStr) return '';
  const date = new Date(createdAtStr);
  date.setDate(date.getDate() + 30);
  const formatted = date.toLocaleDateString('ru-RU', {
    day: 'numeric',
    month: 'short',
  });
  return formatted.replace('.', '');
}

function formatValidUntil(createdAtStr: string): string {
  if (!createdAtStr) {
    return 'Не указано';
  }
  const date = new Date(createdAtStr);
  date.setDate(date.getDate() + 30);
  return date.toLocaleDateString('ru-RU', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  });
}

function formatPeriod(createdAtStr: string): string {
  if (!createdAtStr) {
    return '—';
  }
  const start = new Date(createdAtStr);
  const end = new Date(createdAtStr);
  end.setDate(end.getDate() + 30);

  const startFormatted = start.toLocaleDateString('ru-RU', {
    day: '2-digit',
    month: '2-digit',
  });
  const endFormatted = end.toLocaleDateString('ru-RU', {
    day: '2-digit',
    month: '2-digit',
    year: '2-digit',
  });

  return `${startFormatted} — ${endFormatted}`;
}

function getMonthlyPrice(item: MyRequest): number {
  if (item.totalAmount && item.months && item.months > 0) {
    const total = Number(item.totalAmount);
    if (Number.isFinite(total) && total > 0) {
      return Math.round(total / item.months);
    }
  }
  if (item.totalAmount) {
    const total = Number(item.totalAmount);
    if (Number.isFinite(total) && total > 0) {
      return total;
    }
  }
  const area = item.unitArea ?? 2;
  return Math.round(area * 1150);
}

function isWaitingPayment(statusCode: string | null): boolean {
  if (!statusCode) return false;
  const code = statusCode.toUpperCase();
  return code === 'PENDING' || code === 'WAIT_PAYMENT' || code === 'CREATED' || code === 'NEW';
}

export default function BookingsScreen() {
  const navigation = useNavigation<NativeStackNavigationProp<RootStackParamList>>();

  const [activeTab, setActiveTab] = useState<'active' | 'history'>('active');
  const [requests, setRequests] = useState<MyRequest[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string>('');

  const isInitialLoad = useRef(true);

  const loadRequests = useCallback(async () => {
    if (isInitialLoad.current) {
      setLoading(true);
    }
    try {
      setError('');
      const data = await getMyRequests();
      setRequests(data);
    } catch (err: unknown) {
      if (isInitialLoad.current) {
        const msg = err instanceof Error ? err.message : 'Не удалось загрузить брони';
        setError(msg);
      }
    } finally {
      setLoading(false);
      isInitialLoad.current = false;
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      loadRequests();
    }, [loadRequests]),
  );

  useEffect(() => {
    const unsubscribe = wsService.onMessage(data => {
      if (data?.type === 'STORAGE_UPDATE' || data?.type === 'REQUEST_UPDATE') {
        loadRequests();
      }
    });

    return () => {
      unsubscribe();
    };
  }, [loadRequests]);

  const activeRequests = requests.filter(
    r => !HISTORY_STATUS_CODES.includes((r.statusCode || '').toUpperCase()),
  );
  const historyRequests = requests.filter(r =>
    HISTORY_STATUS_CODES.includes((r.statusCode || '').toUpperCase()),
  );

  const handlePay = (item: MyRequest) => {
    const price = getMonthlyPrice(item);
    Alert.alert(
      'Оплата',
      `Переход к оплате брони бокса ${item.unitNumber ?? ''} на сумму ${price.toLocaleString(
        'ru-RU',
      )} ₽`,
    );
  };

  const handleShowReceipt = (bookingId: number) => {
    Alert.alert('Электронный чек', `Чек по брони №${bookingId} сформирован.`);
  };

  return (
    <View style={bookingsStyles.container}>
      <ScrollView
        showsVerticalScrollIndicator={false}
        contentContainerStyle={bookingsStyles.scrollContent}>
        <View style={bookingsStyles.header}>
          <View style={bookingsStyles.headerTitleRow}>
            <View style={bookingsStyles.headerIconPlaceholder}>
              <HomeScreenHomeIcon width={24} height={24} />
            </View>
            <Text style={bookingsStyles.headerTitle}>Аренда кладовки</Text>
          </View>
        </View>

        <View style={bookingsStyles.mainSection}>
          <Text style={bookingsStyles.screenTitle}>Мои брони</Text>

          <View style={bookingsStyles.tabsContainer}>
            <TouchableOpacity
              activeOpacity={0.8}
              style={[
                bookingsStyles.tabButton,
                activeTab === 'active' && bookingsStyles.tabButtonActive,
              ]}
              onPress={() => setActiveTab('active')}>
              <Text
                style={[
                  bookingsStyles.tabText,
                  activeTab === 'active' && bookingsStyles.tabTextActive,
                ]}>
                Активные
              </Text>
            </TouchableOpacity>

            <TouchableOpacity
              activeOpacity={0.8}
              style={[
                bookingsStyles.tabButton,
                activeTab === 'history' && bookingsStyles.tabButtonActive,
              ]}
              onPress={() => setActiveTab('history')}>
              <Text
                style={[
                  bookingsStyles.tabText,
                  activeTab === 'history' && bookingsStyles.tabTextActive,
                ]}>
                История ({historyRequests.length})
              </Text>
            </TouchableOpacity>
          </View>

          {/* Скелетон показывается ТОЛЬКО если данных в памяти еще нет вообще */}
          {loading && requests.length === 0 ? (
            <View style={bookingsStyles.cardsList}>
              <BookingCardSkeleton />
              <BookingCardSkeleton />
            </View>
          ) : error && requests.length === 0 ? (
            <View style={{paddingVertical: 32, alignItems: 'center'}}>
              <Text style={{color: colors.error, marginBottom: 12}}>{error}</Text>
              <TouchableOpacity
                onPress={loadRequests}
                style={{
                  backgroundColor: colors.bgButtonPrimary,
                  paddingHorizontal: 16,
                  paddingVertical: 8,
                  borderRadius: 12,
                }}>
                <Text style={{color: colors.textButtonChoose, fontWeight: '600'}}>Повторить</Text>
              </TouchableOpacity>
            </View>
          ) : (
            <View style={bookingsStyles.cardsList}>
              {activeTab === 'active' ? (
                activeRequests.length === 0 ? (
                  <View style={bookingsStyles.emptyContainer}>
                    <Text style={bookingsStyles.emptyText}>У вас пока нет активных броней.</Text>
                  </View>
                ) : (
                  activeRequests.map(item => {
                    const price = getMonthlyPrice(item);
                    const formattedAddr = formatAddress(item);
                    const awaitingPay = isWaitingPayment(item.statusCode);
                    const isExpiring = item.statusCode === 'EXPIRING';

                    const badgeText = awaitingPay
                      ? 'Ожидает оплаты'
                      : `Оплачен до ${formatShortPaidUntil(item.createdAt)}`;

                    const validityLabel = awaitingPay ? 'Бронь зафиксирована до' : 'Период аренды';

                    const rawImage =
                      (item as any).unitImageUrl ||
                      (item as any).imageUrl ||
                      (item as any).unitMedia?.[0]?.fileUrl ||
                      (item as any).addressMedia?.[0]?.fileUrl;
                    const unitImageUri = getFullImageUrl(rawImage);

                    return (
                      <View key={item.id} style={bookingsStyles.activeCard}>
                        <View style={bookingsStyles.cardImageContainer}>
                          {unitImageUri ? (
                            <Image
                              source={{uri: unitImageUri}}
                              style={StyleSheet.absoluteFillObject}
                              resizeMode="cover"
                            />
                          ) : (
                            <Text style={bookingsStyles.cardImageEmoji}>📦</Text>
                          )}
                          <View style={bookingsStyles.statusBadge}>
                            <Text
                              style={
                                awaitingPay || isExpiring
                                  ? bookingsStyles.statusBadgeTextWarning
                                  : bookingsStyles.statusBadgeTextNormal
                              }>
                              {badgeText}
                            </Text>
                          </View>
                        </View>

                        <View style={bookingsStyles.activeCardBody}>
                          <View style={bookingsStyles.cardHeaderRow}>
                            <View style={bookingsStyles.addressCol}>
                              <Text style={bookingsStyles.cardStreetTitle}>{formattedAddr}</Text>
                              <View style={bookingsStyles.unitInfoRow}>
                                <View
                                  style={{
                                    width: 12,
                                    height: 14,
                                    marginRight: 6,
                                    justifyContent: 'center',
                                    alignItems: 'center',
                                  }}>
                                  <HomeScreenGeoIcon width={12} height={14} />
                                </View>
                                <Text style={bookingsStyles.unitText}>
                                  {item.unitNumber ?? 'Бокс'}{' '}
                                  {item.unitArea ? `${item.unitArea} м²` : ''}
                                </Text>
                              </View>
                            </View>

                            <View style={bookingsStyles.priceCol}>
                              <Text style={bookingsStyles.priceValue}>
                                {price.toLocaleString('ru-RU')} ₽
                              </Text>
                              <Text style={bookingsStyles.pricePeriod}>/ месяц</Text>
                            </View>
                          </View>

                          <View style={bookingsStyles.validityRow}>
                            <Text style={bookingsStyles.validityLabel}>{validityLabel}</Text>
                            <Text
                              style={
                                awaitingPay || isExpiring
                                  ? bookingsStyles.validityValueExpiring
                                  : bookingsStyles.validityValueNormal
                              }>
                              {formatValidUntil(item.createdAt)}
                            </Text>
                          </View>

                          <TouchableOpacity
                            activeOpacity={0.8}
                            style={bookingsStyles.actionButton}
                            onPress={() => handlePay(item)}>
                            <BankCardIcon width={16} height={14} />
                            <Text style={bookingsStyles.actionButtonText}>Оплатить</Text>
                          </TouchableOpacity>
                        </View>
                      </View>
                    );
                  })
                )
              ) : historyRequests.length === 0 ? (
                <View style={bookingsStyles.emptyContainer}>
                  <Text style={bookingsStyles.emptyText}>История бронирований пуста.</Text>
                </View>
              ) : (
                historyRequests.map(item => {
                  const price = getMonthlyPrice(item);
                  const formattedAddr = formatAddress(item);

                  const rawImage =
                    (item as any).unitImageUrl ||
                    (item as any).imageUrl ||
                    (item as any).unitMedia?.[0]?.fileUrl ||
                    (item as any).addressMedia?.[0]?.fileUrl;
                  const unitImageUri = getFullImageUrl(rawImage);

                  return (
                    <View key={item.id} style={bookingsStyles.historyCard}>
                      <View style={bookingsStyles.cardImageContainer}>
                        {unitImageUri ? (
                          <Image
                            source={{uri: unitImageUri}}
                            style={StyleSheet.absoluteFillObject}
                            resizeMode="cover"
                          />
                        ) : (
                          <Text style={bookingsStyles.cardImageEmoji}>📦</Text>
                        )}
                      </View>

                      <View style={bookingsStyles.historyCardBody}>
                        <View style={bookingsStyles.cardHeaderRow}>
                          <View style={bookingsStyles.addressCol}>
                            <Text style={bookingsStyles.historyStreetTitle}>{formattedAddr}</Text>
                            <View style={bookingsStyles.unitInfoRow}>
                              <View
                                style={{
                                  width: 12,
                                  height: 14,
                                  marginRight: 6,
                                  justifyContent: 'center',
                                  alignItems: 'center',
                                }}>
                                <HomeScreenGeoIcon width={12} height={14} />
                              </View>
                              <Text style={bookingsStyles.historyUnitText}>
                                {item.unitNumber ?? 'Бокс'}{' '}
                                {item.unitArea ? `${item.unitArea} м²` : ''}
                              </Text>
                            </View>
                          </View>

                          <View style={bookingsStyles.priceCol}>
                            <Text style={bookingsStyles.priceValue}>
                              {price.toLocaleString('ru-RU')} ₽
                            </Text>
                            <Text style={bookingsStyles.pricePeriod}>/ месяц</Text>
                          </View>
                        </View>

                        <View style={bookingsStyles.periodBox}>
                          <View style={bookingsStyles.periodLabelRow}>
                            <PeriodIcon width={14} height={15} />
                            <Text style={bookingsStyles.periodLabel}>Период</Text>
                          </View>
                          <Text style={bookingsStyles.periodValue}>
                            {formatPeriod(item.createdAt)}
                          </Text>
                        </View>

                        <TouchableOpacity
                          activeOpacity={0.8}
                          style={bookingsStyles.actionButton}
                          onPress={() => handleShowReceipt(item.id)}>
                          <CheckIcon width={16} height={16} />
                          <Text style={bookingsStyles.actionButtonText}>Электронный чек</Text>
                        </TouchableOpacity>
                      </View>
                    </View>
                  );
                })
              )}
            </View>
          )}

          <View style={bookingsStyles.bottomButtonWrapper}>
            <TouchableOpacity
              activeOpacity={0.8}
              style={bookingsStyles.bookMoreButton}
              onPress={() => navigation.navigate('Home')}>
              <PlusIcon width={12} height={12} />
              <Text style={bookingsStyles.bookMoreButtonText}>Забронировать еще кладовку</Text>
            </TouchableOpacity>
          </View>
        </View>
      </ScrollView>

      <BottomNav activeTab="Bookings" />
    </View>
  );
}
