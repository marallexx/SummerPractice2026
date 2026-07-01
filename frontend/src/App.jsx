import React, { useState, useEffect } from 'react';
import { Card, Button, Form, Input, Select, message, Spin, Space, Divider, Typography } from 'antd';
import { LogoutOutlined, PlusOutlined, DeleteOutlined } from '@ant-design/icons';
import axios from 'axios';

const { Text, Title } = Typography;

const API_AUTH = 'http://localhost:8080/api/auth';
const API_BASE = 'http://localhost:8080/api/v1';

// Настройка глобального времени отображения алертов на 4 секунды
message.config({
  duration: 4,
  maxCount: 3,
});

// Настройка Axios инстанса с интерцепторами для автоматического Refresh Token
const api = axios.create({ baseURL: API_BASE });

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
}, (error) => Promise.reject(error));

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;
      try {
        const refreshToken = localStorage.getItem('refreshToken');
        const res = await axios.post(`${API_AUTH}/refresh`, { refreshToken });
        const { accessToken } = res.data;
        localStorage.setItem('accessToken', accessToken);
        originalRequest.headers.Authorization = `Bearer ${accessToken}`;
        return api(originalRequest);
      } catch (refreshError) {
        localStorage.clear();
        window.location.reload();
        return Promise.reject(refreshError);
      }
    }
    return Promise.reject(error);
  }
);

export default function App() {
  // Экраны: 'REGISTER' | 'PROFILE_SETUP' | 'MAIN'
  const [screen, setScreen] = useState('REGISTER');
  const [loading, setLoading] = useState(false);

  // Данные текущей сессии
  const [userRole, setUserRole] = useState('');
  const [username, setUsername] = useState('');
  const [userEmail, setUserEmail] = useState('');
  const [profileData, setProfileData] = useState(null);

  // Списки для отображения в интерфейсе
  const [students, setStudents] = useState([]);
  const [teachers, setTeachers] = useState([]);

  // Дополнительные состояния для формы учителя
  const [tempGroups, setTempGroups] = useState([]);
  const [groupInput, setGroupInput] = useState('');
  const [selectedGroup, setSelectedGroup] = useState('');

  const [mainForm] = Form.useForm();

  // Регулярное выражение для пароля: минимум 5 символов, заглавная, строчная английские буквы, цифра
  const PASSWORD_REGEX = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)[a-zA-Z\d]{5,}$/;

  // Проверка сессии при перезагрузке
  useEffect(() => {
    const token = localStorage.getItem('accessToken');
    const savedRole = localStorage.getItem('userRole');
    const savedUsername = localStorage.getItem('username');
    const savedEmail = localStorage.getItem('userEmail');
    if (token && savedRole) {
      setUserRole(savedRole);
      setUsername(savedUsername || '');
      setUserEmail(savedEmail || '');
      setScreen('MAIN');
      fetchMainData(savedRole);
    }
  }, []);

  const fetchMainData = async (role) => {
    try {
      if (role === 'STUDENT') {
        const resStud = await api.get('/students');
        setStudents(resStud.data || []);
        const resTeach = await api.get('/teachers');
        setTeachers(resTeach.data || []);

        const currentStudent = resStud.data?.find(s => s.id !== null);
        if (currentStudent) {
          setProfileData(currentStudent);
          mainForm.setFieldsValue(currentStudent);
        }
      } else if (role === 'TEACHER') {
        const resTeach = await api.get('/teachers');
        setTeachers(resTeach.data || []);
        const currentTeacher = resTeach.data?.[0];
        if (currentTeacher) {
          setProfileData(currentTeacher);
          mainForm.setFieldsValue(currentTeacher);
          if (currentTeacher.groupNames?.length > 0) {
            setSelectedGroup(currentTeacher.groupNames[0]);
          }
        }
        const resStud = await api.get('/students');
        setStudents(resStud.data || []);
      }
    } catch (e) {
      message.error('Ошибка загрузки данных списков');
    }
  };

  const handleRegister = async (values) => {
    if (values.password !== values.confirmPassword) {
      return message.error('Пароли не совпадают!');
    }
    if (!PASSWORD_REGEX.test(values.password)) {
      return message.error('Пароль не удовлетворяет требованиям безопасности!');
    }

    setLoading(true);
    try {
      // 1. Регистрация аккаунта (передаем email на бэкенд)
      await axios.post(`${API_AUTH}/register`, {
        username: values.username,
        email: values.email,
        password: values.password,
        role: values.role
      });

      // 2. Автоматический Логин
      const loginRes = await axios.post(`${API_AUTH}/login`, {
        username: values.username,
        password: values.password
      });

      localStorage.setItem('accessToken', loginRes.data.accessToken);
      localStorage.setItem('refreshToken', loginRes.data.refreshToken);
      localStorage.setItem('userRole', values.role);
      localStorage.setItem('username', values.username);
      localStorage.setItem('userEmail', values.email);

      setUserRole(values.role);
      setUsername(values.username);
      setUserEmail(values.email);
      message.success('Аккаунт создан! Заполните данные профиля.');
      setScreen('PROFILE_SETUP');
    } catch (e) {
      message.error(e.response?.data?.message || 'Ошибка регистрации');
    } finally {
      setLoading(false);
    }
  };

  const handleProfileSetup = async (values) => {
    setLoading(true);
    try {
      if (userRole === 'STUDENT') {
        await api.put('/students/0', { fio: values.fio, phoneNumber: values.phoneNumber });
      } else if (userRole === 'TEACHER') {
        await api.put('/teachers/0', {
          fio: values.fio,
          phoneNumber: values.phoneNumber,
          groupNames: tempGroups
        });
      }
      message.success('Профиль успешно сохранен!');
      setScreen('MAIN');
      fetchMainData(userRole);
    } catch (e) {
      message.error('Не удалось сохранить профиль');
    } finally {
      setLoading(false);
    }
  };

  const handleUpdateMainProfile = async (values) => {
    if (values.password && !PASSWORD_REGEX.test(values.password)) {
      return message.error('Новый пароль не удовлетворяет требованиям безопасности!');
    }
    if (values.password !== values.confirmPassword) {
      return message.error('Новые пароли не совпадают!');
    }

    try {
      if (userRole === 'STUDENT') {
        const updated = await api.put(`/students/${profileData?.id || 0}`, {
          ...profileData,
          fio: values.fio,
          phoneNumber: values.phoneNumber
        });
        setProfileData(updated.data);
        message.success('Личные данные студента обновлены');
      } else if (userRole === 'TEACHER') {
        const updated = await api.put(`/teachers/${profileData?.id || 0}`, {
          ...profileData,
          fio: values.fio,
          phoneNumber: values.phoneNumber
        });
        setProfileData(updated.data);
        message.success('Личные данные преподавателя обновлены');
      }
    } catch (e) {
      message.error('Ошибка при обновлении данных');
    }
  };

  const handleLogout = () => {
    localStorage.clear();
    setScreen('REGISTER');
    setUserRole('');
    setUserEmail('');
    setProfileData(null);
    setStudents([]);
    setTeachers([]);
    setTempGroups([]);
    window.location.reload();
  };

  const addGroupTag = () => {
    if (groupInput.trim() && !tempGroups.includes(groupInput.trim())) {
      setTempGroups([...tempGroups, groupInput.trim()]);
      setGroupInput('');
    }
  };

  const removeGroupTag = (gName) => {
    setTempGroups(tempGroups.filter(g => g !== gName));
  };

  const renderUserRow = (fio, nick, roleLabel) => (
    <div key={nick + fio} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '10px 0', borderBottom: '1px solid #f0f0f0' }}>
      <Space direction="vertical" size={0}>
        <Text strong>{fio}</Text>
        <Text type="secondary" style={{ fontSize: '12px' }}>{nick}</Text>
      </Space>
      <Text style={{ backgroundColor: '#f0f2f5', padding: '4px 10px', borderRadius: '6px', fontSize: '13px' }}>{roleLabel}</Text>
    </div>
  );

  return (
    <div style={{ display: 'flex', justifyContent: 'center', backgroundColor: '#f4f6f9', minHeight: '100vh', padding: '40px 16px' }}>
      <div style={{ width: '100%', maxWidth: '520px', display: 'flex', flexDirection: 'column', gap: '24px' }}>

        {/* ЭКРАН 1: РЕГИСТРАЦИЯ */}
        {screen === 'REGISTER' && (
          <Card title={<Title level={3} style={{ textAlign: 'center', margin: 0 }}>Регистрация</Title>} bordered={false} style={{ borderRadius: '16px', boxShadow: '0 4px 12px rgba(0,0,0,0.05)' }}>
            <Form layout="vertical" onFinish={handleRegister} requiredMark={false}>
              <Form.Item label="Имя пользователя" name="username" rules={[{ required: true, message: 'Введите логин' }]}><Input placeholder="username" /></Form.Item>
              <Form.Item label="Email" name="email" rules={[{ required: true, type: 'email', message: 'Введите корректный email' }]}><Input placeholder="example@mail.com" /></Form.Item>
              <Form.Item
                label="Пароль"
                name="password"
                extra="Минимум 5 символов, заглавная и строчная латинские буквы, 1 цифра"
                rules={[{ required: true, message: 'Введите пароль' }]}
              >
                <Input.Password placeholder="••••••••" />
              </Form.Item>
              <Form.Item label="Повторите пароль" name="confirmPassword" rules={[{ required: true, message: 'Повторите пароль' }]}><Input.Password placeholder="••••••••" /></Form.Item>
              <Form.Item label="Выберите роль" name="role" rules={[{ required: true, message: 'Выберите вашу роль' }]}>
                <Select placeholder="Не выбрано">
                  <Select.Option value="STUDENT">Студент</Select.Option>
                  <Select.Option value="TEACHER">Преподаватель</Select.Option>
                </Select>
              </Form.Item>
              <Form.Item style={{ marginBottom: 0 }}><Button type="primary" htmlType="submit" block loading={loading}>Зарегистрироваться</Button></Form.Item>
            </Form>
          </Card>
        )}

        {/* ЭКРАН 2: ЗАПОЛНЕНИЕ ДАННЫХ ПРОФИЛЯ */}
        {screen === 'PROFILE_SETUP' && (
          <Card title={<Title level={4} style={{ margin: 0 }}>Заполнение профиля ({userRole === 'STUDENT' ? 'Студент' : 'Преподаватель'})</Title>} bordered={false} style={{ borderRadius: '16px', boxShadow: '0 4px 12px rgba(0,0,0,0.05)' }}>
            <Form layout="vertical" onFinish={handleProfileSetup}>
              <Form.Item label="ФИО" name="fio" rules={[{ required: true, message: 'Введите ФИО' }]}><Input placeholder="Иванов Иван Иванович" /></Form.Item>
              <Form.Item label="Номер телефона" name="phoneNumber" rules={[{ required: true, message: 'Введите номер телефона' }]}><Input placeholder="+79991112233" /></Form.Item>

              {userRole === 'TEACHER' && (
                <Form.Item label="Список групп, в которых ведёте занятия">
                  <Space.Compact style={{ width: '100%', marginBottom: '8px' }}>
                    <Input value={groupInput} onChange={e => setGroupInput(e.target.value)} placeholder="Например: ИФСТ-31" onPressEnter={addGroupTag} />
                    <Button type="primary" icon={<PlusOutlined />} onClick={addGroupTag}>Добавить</Button>
                  </Space.Compact>
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px', marginTop: '8px' }}>
                    {tempGroups.map(g => (
                      <span key={g} style={{ background: '#e6f7ff', border: '1px solid #91d5ff', padding: '4px 8px', borderRadius: '4px', fontSize: '13px' }}>
                        {g} <DeleteOutlined style={{ color: '#ff4d4f', marginLeft: '6px', cursor: 'pointer' }} onClick={() => removeGroupTag(g)} />
                      </span>
                    ))}
                  </div>
                </Form.Item>
              )}

              <Form.Item style={{ marginBottom: 0, marginTop: '16px' }}><Button type="primary" htmlType="submit" block loading={loading}>Сохранить данные</Button></Form.Item>
            </Form>
          </Card>
        )}

        {/* ЭКРАН 3: ОСНОВНАЯ СТРАНИЦА ПРИЛОЖЕНИЯ */}
        {screen === 'MAIN' && (
          <>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <Space direction="vertical" size={0}>
                <Text type="secondary">Вы вошли как: <b>{username}</b> ({userRole})</Text>
                <Text type="secondary" style={{ fontSize: '12px' }}>Email: {userEmail}</Text>
              </Space>
              <Button type="text" danger icon={<LogoutOutlined />} onClick={handleLogout}>Выйти</Button>
            </div>

            {/* Карточка 1: Редактирование профиля */}
            <Card title="Личный кабинет" bordered={false} style={{ borderRadius: '16px', boxShadow: '0 4px 12px rgba(0,0,0,0.04)' }}>
              <Form form={mainForm} layout="vertical" onFinish={handleUpdateMainProfile}>
                <Form.Item label="ФИО" name="fio" rules={[{ required: true }]}><Input /></Form.Item>
                <Form.Item label="Номер телефона" name="phoneNumber"><Input /></Form.Item>

                <Form.Item label="Email (Нельзя изменить)">
                  <Input value={userEmail} disabled style={{ color: '#000', background: '#f5f5f5' }} />
                </Form.Item>

                {userRole === 'STUDENT' && (
                  <Form.Item label="Ваша группа (Задаётся администратором)">
                    <Input value={profileData?.groupName || 'Группа не назначена'} disabled style={{ color: '#000', background: '#f5f5f5' }} />
                  </Form.Item>
                )}

                {userRole === 'TEACHER' && (
                  <Form.Item label="Ваши группы">
                    <div style={{ display: 'flex', flexWrap: 'wrap', gap: '6px' }}>
                      {profileData?.groupNames?.map(g => (
                        <span key={g} style={{ background: '#f5f5f5', padding: '4px 10px', borderRadius: '4px', fontSize: '12px', border: '1px solid #d9d9d9' }}>{g}</span>
                      )) || '—'}
                    </div>
                  </Form.Item>
                )}

                <Divider style={{ margin: '12px 0' }} />
                <Form.Item label="Изменить пароль" name="password" extra="Минимум 5 символов, A-Z, a-z, 0-9"><Input.Password placeholder="Новый пароль" /></Form.Item>
                <Form.Item label="Повторите новый пароль" name="confirmPassword"><Input.Password placeholder="Повторите новый пароль" /></Form.Item>

                <Form.Item style={{ marginBottom: 0 }}><Button type="primary" htmlType="submit" block>Сохранить изменения</Button></Form.Item>
              </Form>
            </Card>

            {/* Карточка 2: Списки для Студента */}
            {userRole === 'STUDENT' && (
              <Card title="Пользователи системы" bordered={false} style={{ borderRadius: '16px', boxShadow: '0 4px 12px rgba(0,0,0,0.04)' }}>
                <Title level={5} style={{ marginTop: 0, color: '#1890ff' }}>Преподаватели</Title>
                {teachers.length === 0 ? <Text type="secondary">Нет доступных преподавателей</Text> :
                  teachers.map(t => renderUserRow(t.fio, t.phoneNumber || 'teacher', 'Преподаватель'))}

                <Divider style={{ margin: '16px 0' }} />

                <Title level={5} style={{ color: '#52c41a' }}>Студенты вашей группы</Title>
                {students.length === 0 ? <Text type="secondary">Нет доступных студентов</Text> :
                  students.map(s => renderUserRow(s.fio, s.groupName || 'student', 'Студент'))}
              </Card>
            )}

            {/* Карточка 2: Списки для Преподавателя */}
            {userRole === 'TEACHER' && (
              <Card title="Студенты по группам" bordered={false} style={{ borderRadius: '16px', boxShadow: '0 4px 12px rgba(0,0,0,0.04)' }}>
                <div style={{ marginBottom: '16px' }}>
                  <Text style={{ marginRight: '10px' }}>Выберите группу:</Text>
                  <Select style={{ width: '160px' }} value={selectedGroup} onChange={value => setSelectedGroup(value)} placeholder="Группа">
                    {profileData?.groupNames?.map(g => (
                      <Select.Option key={g} value={g}>{g}</Select.Option>
                    ))}
                  </Select>
                </div>

                <Divider style={{ margin: '12px 0' }} />

                {students.filter(s => s.groupName === selectedGroup).length === 0 ? (
                  <Text type="secondary">В этой группе пока нет зарегистрированных студентов</Text>
                ) : (
                  students.filter(s => s.groupName === selectedGroup).map(s => renderUserRow(s.fio, s.phoneNumber || 'student', 'Студент'))
                )}
              </Card>
            )}
          </>
        )}
      </div>
    </div>
  );
}