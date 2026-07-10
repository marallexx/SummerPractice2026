import React, { useEffect, useState } from 'react';
import {
  Alert,
  Button,
  Card,
  Divider,
  Form,
  Input,
  Modal,
  Select,
  Space,
  Spin,
  Typography,
  Upload,
  message
} from 'antd';
import { EditOutlined, InboxOutlined, LogoutOutlined, UploadOutlined } from '@ant-design/icons';
import axios from 'axios';

const { Text, Title } = Typography;
const API_AUTH = 'http://localhost:8080/api/auth';
const API_BASE = 'http://localhost:8080/api/v1';
const PASSWORD_REGEX = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)[a-zA-Z\d]{5,}$/;

message.config({ duration: 4, maxCount: 3 });
const api = axios.create({ baseURL: API_BASE });

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    if (error.response?.status === 401 && originalRequest && !originalRequest._retry) {
      originalRequest._retry = true;
      try {
        const refreshToken = localStorage.getItem('refreshToken');
        const response = await axios.post(`${API_AUTH}/refresh`, { refreshToken });
        localStorage.setItem('accessToken', response.data.accessToken);
        originalRequest.headers.Authorization = `Bearer ${response.data.accessToken}`;
        return api(originalRequest);
      } catch (refreshError) {
        localStorage.clear();
        window.location.assign('/');
        return Promise.reject(refreshError);
      }
    }
    return Promise.reject(error);
  }
);

export default function App() {
  const [screen, setScreen] = useState('LOGIN');
  const [loading, setLoading] = useState(false);
  const [userRole, setUserRole] = useState('');
  const [username, setUsername] = useState('');
  const [userEmail, setUserEmail] = useState('');
  const [profileData, setProfileData] = useState(null);
  const [students, setStudents] = useState([]);
  const [teachers, setTeachers] = useState([]);
  const [groups, setGroups] = useState([]);
  const [selectedGroup, setSelectedGroup] = useState('');
  const [editTarget, setEditTarget] = useState(null);
  const [registrationToken, setRegistrationToken] = useState('');
  const [registrationPreview, setRegistrationPreview] = useState(null);
  const [selectedCsv, setSelectedCsv] = useState(null);
  const [importResult, setImportResult] = useState(null);

  const [loginForm] = Form.useForm();
  const [confirmationForm] = Form.useForm();
  const [mainForm] = Form.useForm();
  const [passwordForm] = Form.useForm();
  const [editForm] = Form.useForm();

  useEffect(() => {
    const tokenFromUrl = new URLSearchParams(window.location.search).get('registrationToken');
    if (tokenFromUrl) {
      setRegistrationToken(tokenFromUrl);
      setScreen('CONFIRM_REGISTRATION');
      loadRegistrationPreview(tokenFromUrl);
      return;
    }

    const token = localStorage.getItem('accessToken');
    const savedRole = localStorage.getItem('userRole');
    if (token && savedRole) {
      setUserRole(savedRole);
      setUsername(localStorage.getItem('username') || '');
      setUserEmail(localStorage.getItem('userEmail') || '');
      setScreen('MAIN');
      fetchMainData(savedRole);
    }
  }, []);

  const loadRegistrationPreview = async (token) => {
    setLoading(true);
    try {
      const response = await axios.get(`${API_AUTH}/registration-requests/preview`, { params: { token } });
      setRegistrationPreview(response.data);
    } catch (error) {
      message.error(error.response?.data?.message || 'Ссылка регистрации недействительна');
      setRegistrationPreview(null);
    } finally {
      setLoading(false);
    }
  };

  const saveSession = (loginResponse, login, email, role) => {
    localStorage.setItem('accessToken', loginResponse.accessToken);
    localStorage.setItem('refreshToken', loginResponse.refreshToken);
    localStorage.setItem('userRole', role);
    localStorage.setItem('username', login);
    localStorage.setItem('userEmail', email || '');
    setUserRole(role);
    setUsername(login);
    setUserEmail(email || '');
  };

  const handleLogin = async (values) => {
    setLoading(true);
    try {
      const loginResponse = await axios.post(`${API_AUTH}/login`, values);
      const payload = JSON.parse(atob(loginResponse.data.accessToken.split('.')[1]));
      const role = String(payload.role || '').replace('ROLE_', '');
      saveSession(loginResponse.data, values.username, '', role);
      setScreen('MAIN');
      await fetchMainData(role);
    } catch (error) {
      message.error(error.response?.data?.message || 'Неверное имя пользователя или пароль');
    } finally {
      setLoading(false);
    }
  };

  const handleRegistrationConfirmation = async (values) => {
    if (values.password !== values.confirmPassword) {
      message.error('Пароли не совпадают');
      return;
    }
    if (!PASSWORD_REGEX.test(values.password)) {
      message.error('Пароль не удовлетворяет требованиям безопасности');
      return;
    }
    setLoading(true);
    try {
      await axios.post(`${API_AUTH}/registration-requests/confirm`, {
        token: registrationToken,
        username: values.username,
        password: values.password,
        phoneNumber: values.phoneNumber
      });
      const loginResponse = await axios.post(`${API_AUTH}/login`, {
        username: values.username,
        password: values.password
      });
      const role = registrationPreview.role;
      saveSession(loginResponse.data, values.username, registrationPreview.email, role);
      window.history.replaceState({}, '', window.location.pathname);
      setScreen('MAIN');
      message.success('Регистрация завершена');
      await fetchMainData(role);
    } catch (error) {
      message.error(error.response?.data?.message || 'Не удалось завершить регистрацию');
    } finally {
      setLoading(false);
    }
  };

  const fetchMainData = async (role = userRole) => {
    setLoading(true);
    try {
      const [studentsResponse, teachersResponse] = await Promise.all([api.get('/students'), api.get('/teachers')]);
      const loadedStudents = studentsResponse.data || [];
      const loadedTeachers = teachersResponse.data || [];
      setStudents(loadedStudents);
      setTeachers(loadedTeachers);

      if (role === 'STUDENT') {
        const currentStudent = loadedStudents.find((student) => student.currentUser);
        setProfileData(currentStudent || null);
        mainForm.setFieldsValue(currentStudent || {});
      }
      if (role === 'TEACHER') {
        const currentTeacher = loadedTeachers.find((teacher) => teacher.currentUser);
        setProfileData(currentTeacher || null);
        mainForm.setFieldsValue(currentTeacher || {});
        setSelectedGroup(currentTeacher?.groupNames?.[0] || '');
      }
      if (role === 'ADMIN') {
        const groupsResponse = await api.get('/groups');
        setGroups(groupsResponse.data || []);
        setProfileData(null);
      }
    } catch (error) {
      message.error(error.response?.data?.message || 'Ошибка загрузки данных');
    } finally {
      setLoading(false);
    }
  };

  const handleOwnProfileUpdate = async (values) => {
    if (!profileData) return;
    try {
      const endpoint = userRole === 'STUDENT' ? `/students/${profileData.id}` : `/teachers/${profileData.id}`;
      const response = await api.put(endpoint, { ...profileData, fio: values.fio, phoneNumber: values.phoneNumber });
      setProfileData(response.data);
      mainForm.setFieldsValue(response.data);
      message.success('Личные данные обновлены');
      await fetchMainData(userRole);
    } catch (error) {
      message.error(error.response?.data?.message || 'Не удалось обновить личные данные');
    }
  };

  const handlePasswordChange = async (values) => {
    if (values.newPassword !== values.confirmPassword) return message.error('Новые пароли не совпадают');
    if (!PASSWORD_REGEX.test(values.newPassword)) return message.error('Новый пароль не удовлетворяет требованиям безопасности');
    try {
      await api.put('/users/me/password', { currentPassword: values.currentPassword, newPassword: values.newPassword });
      passwordForm.resetFields();
      message.success('Пароль изменён');
    } catch (error) {
      message.error(error.response?.data?.message || 'Не удалось изменить пароль');
    }
  };

  const handleCsvImport = async () => {
    if (!selectedCsv) return message.error('Выберите CSV-файл');
    const data = new FormData();
    data.append('file', selectedCsv);
    setLoading(true);
    setImportResult(null);
    try {
      const response = await api.post('/registration-requests/import', data, { headers: { 'Content-Type': 'multipart/form-data' } });
      setImportResult(response.data);
      message.success(`Заявки созданы: ${response.data.requestsCreated}`);
    } catch (error) {
      const body = error.response?.data;
      if (body?.errors && Array.isArray(body.errors)) {
        setImportResult({ importErrors: body.errors });
      }
      message.error(body?.message || 'Не удалось обработать CSV-файл');
    } finally {
      setLoading(false);
    }
  };

  const openEditor = (type, entity) => {
    setEditTarget({ type, entity });
    editForm.setFieldsValue({ fio: entity.fio, phoneNumber: entity.phoneNumber, groupName: entity.groupName, groupNames: entity.groupNames || [] });
  };

  const saveEditor = async (values) => {
    if (!editTarget) return;
    const { type, entity } = editTarget;
    try {
      const payload = type === 'student'
        ? { id: entity.id, fio: values.fio, phoneNumber: values.phoneNumber, groupName: userRole === 'ADMIN' ? values.groupName : entity.groupName }
        : { id: entity.id, fio: values.fio, phoneNumber: values.phoneNumber, groupNames: userRole === 'ADMIN' ? (values.groupNames || []) : entity.groupNames };
      await api.put(`/${type === 'student' ? 'students' : 'teachers'}/${entity.id}`, payload);
      setEditTarget(null);
      message.success('Данные пользователя обновлены');
      await fetchMainData(userRole);
    } catch (error) {
      message.error(error.response?.data?.message || 'Не удалось обновить пользователя');
    }
  };

  const handleLogout = () => {
    localStorage.clear();
    setScreen('LOGIN');
    setUserRole(''); setUsername(''); setUserEmail(''); setProfileData(null);
    setStudents([]); setTeachers([]); setGroups([]); setImportResult(null);
    loginForm.resetFields(); mainForm.resetFields(); passwordForm.resetFields();
  };

  const renderUserRow = (entity, roleLabel, canEdit, type, subtitle) => (
    <div key={`${type}-${entity.id}`} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, padding: '10px 0', borderBottom: '1px solid #f0f0f0' }}>
      <Space direction="vertical" size={0} style={{ minWidth: 0 }}>
        <Text strong>{entity.fio}{entity.currentUser ? ' (вы)' : ''}</Text>
        <Text type="secondary" style={{ fontSize: 12 }}>{subtitle}</Text>
      </Space>
      <Space>
        <Text style={{ background: '#f0f2f5', padding: '4px 10px', borderRadius: 6, fontSize: 13 }}>{roleLabel}</Text>
        {canEdit && <Button size="small" icon={<EditOutlined />} onClick={() => openEditor(type, entity)}>Изменить</Button>}
      </Space>
    </div>
  );

  const visibleTeacherStudents = selectedGroup ? students.filter((student) => student.groupName === selectedGroup) : students;
  const profileTitle = userRole === 'STUDENT' ? 'Личный кабинет студента' : 'Личный кабинет преподавателя';

  return (
    <div style={{ display: 'flex', justifyContent: 'center', minHeight: '100vh', padding: '40px 16px', background: '#f4f6f9' }}>
      <div style={{ width: '100%', maxWidth: 760, display: 'flex', flexDirection: 'column', gap: 24 }}>
        {screen === 'LOGIN' && (
          <Card title={<Title level={3} style={{ margin: 0, textAlign: 'center' }}>Вход</Title>} bordered={false}>
            <Form form={loginForm} layout="vertical" onFinish={handleLogin} requiredMark={false}>
              <Form.Item label="Имя пользователя" name="username" rules={[{ required: true, message: 'Введите имя пользователя' }]}><Input /></Form.Item>
              <Form.Item label="Пароль" name="password" rules={[{ required: true, message: 'Введите пароль' }]}><Input.Password /></Form.Item>
              <Button type="primary" htmlType="submit" block loading={loading}>Войти</Button>
            </Form>
            <Divider />
            <Text type="secondary">Новые учётные записи создаются администратором через CSV-заявки. Ссылка для завершения регистрации приходит на email.</Text>
          </Card>
        )}

        {screen === 'CONFIRM_REGISTRATION' && (
          <Card title={<Title level={3} style={{ margin: 0 }}>Завершение регистрации</Title>} bordered={false}>
            {loading && !registrationPreview && <Spin />}
            {!loading && !registrationPreview && <Alert type="error" showIcon message="Ссылка недействительна или срок её действия истёк" />}
            {registrationPreview && (
              <>
                <Alert type="info" showIcon message={`Заявка: ${registrationPreview.fullName}`} description={`Роль: ${registrationPreview.role === 'STUDENT' ? 'студент' : 'преподаватель'}. Группы: ${registrationPreview.groupNames.join(', ')}. Ссылка действует до ${new Date(registrationPreview.expiresAt).toLocaleString()}.`} />
                <Divider />
                <Form form={confirmationForm} layout="vertical" onFinish={handleRegistrationConfirmation} requiredMark={false}>
                  <Form.Item label="Имя пользователя" name="username" rules={[{ required: true, message: 'Введите имя пользователя' }]}><Input /></Form.Item>
                  <Form.Item label="Номер телефона" name="phoneNumber" rules={[{ required: true, message: 'Введите номер телефона' }]}><Input placeholder="+79991112233" /></Form.Item>
                  <Form.Item label="Пароль" name="password" rules={[{ required: true, message: 'Введите пароль' }]} extra="Не менее 5 символов, заглавная и строчная латинские буквы, цифра"><Input.Password /></Form.Item>
                  <Form.Item label="Повторите пароль" name="confirmPassword" rules={[{ required: true, message: 'Повторите пароль' }]}><Input.Password /></Form.Item>
                  <Button type="primary" htmlType="submit" block loading={loading}>Завершить регистрацию</Button>
                </Form>
              </>
            )}
          </Card>
        )}

        {screen === 'MAIN' && (
          <>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <Space direction="vertical" size={0}>
                <Text type="secondary">Вы вошли как: <b>{username}</b> ({userRole})</Text>
                {userEmail && <Text type="secondary" style={{ fontSize: 12 }}>Email: {userEmail}</Text>}
              </Space>
              <Button type="text" danger icon={<LogoutOutlined />} onClick={handleLogout}>Выйти</Button>
            </div>
            {loading && <Spin />}

            {(userRole === 'STUDENT' || userRole === 'TEACHER') && profileData && (
              <Card title={profileTitle} bordered={false}>
                <Form form={mainForm} layout="vertical" onFinish={handleOwnProfileUpdate}>
                  <Form.Item label="ФИО" name="fio" rules={[{ required: true, message: 'Введите ФИО' }]}><Input /></Form.Item>
                  <Form.Item label="Номер телефона" name="phoneNumber" rules={[{ required: true, message: 'Введите номер телефона' }]}><Input /></Form.Item>
                  {userRole === 'STUDENT' && <Form.Item label="Группа"><Input value={profileData.groupName || 'Не назначена'} disabled /></Form.Item>}
                  {userRole === 'TEACHER' && <Form.Item label="Ваши группы"><Select value={profileData.groupNames || []} mode="multiple" disabled /></Form.Item>}
                  <Button type="primary" htmlType="submit" block>Сохранить личные данные</Button>
                </Form>
              </Card>
            )}

            {(userRole === 'STUDENT' || userRole === 'TEACHER') && (
              <Card title="Смена пароля" bordered={false}>
                <Form form={passwordForm} layout="vertical" onFinish={handlePasswordChange}>
                  <Form.Item label="Текущий пароль" name="currentPassword" rules={[{ required: true, message: 'Введите текущий пароль' }]}><Input.Password /></Form.Item>
                  <Form.Item label="Новый пароль" name="newPassword" rules={[{ required: true, message: 'Введите новый пароль' }]}><Input.Password /></Form.Item>
                  <Form.Item label="Повторите новый пароль" name="confirmPassword" rules={[{ required: true, message: 'Введите новый пароль повторно' }]}><Input.Password /></Form.Item>
                  <Button htmlType="submit" block>Изменить пароль</Button>
                </Form>
              </Card>
            )}

            {userRole === 'STUDENT' && <Card title="Доступные пользователи" bordered={false}>
              <Title level={5}>Преподаватели вашей группы</Title>
              {teachers.length ? teachers.map((teacher) => renderUserRow(teacher, 'Преподаватель', false, 'teacher', teacher.groupNames?.join(', ') || 'Группы не назначены')) : <Text type="secondary">Нет назначенных преподавателей</Text>}
              <Divider /><Title level={5}>Одногруппники</Title>
              {students.length ? students.map((student) => renderUserRow(student, 'Студент', false, 'student', student.groupName || 'Группа не назначена')) : <Text type="secondary">Нет студентов</Text>}
            </Card>}

            {userRole === 'TEACHER' && <Card title="Студенты назначенных групп" bordered={false}>
              <Select style={{ width: 220, marginBottom: 12 }} value={selectedGroup || undefined} placeholder="Выберите группу" options={(profileData?.groupNames || []).map((name) => ({ value: name, label: name }))} onChange={setSelectedGroup} />
              {visibleTeacherStudents.length ? visibleTeacherStudents.map((student) => renderUserRow(student, 'Студент', true, 'student', student.groupName || 'Группа не назначена')) : <Text type="secondary">В выбранной группе нет студентов</Text>}
            </Card>}

            {userRole === 'ADMIN' && <>
              <Card title="Импорт заявок на регистрацию" bordered={false}>
                <Text>CSV: <code>ФИО, роль, email, группа</code>. Для преподавателя можно повторять email в нескольких строках, указывая разные группы.</Text>
                <Upload accept=".csv,text/csv" maxCount={1} beforeUpload={(file) => { setSelectedCsv(file); return false; }} onRemove={() => setSelectedCsv(null)}>
                  <Button icon={<UploadOutlined />} style={{ marginTop: 16 }}>Выбрать CSV</Button>
                </Upload>
                <Button type="primary" loading={loading} disabled={!selectedCsv} onClick={handleCsvImport}>Создать заявки и отправить письма</Button>
                {importResult?.importErrors && <Alert style={{ marginTop: 16 }} type="error" showIcon message="CSV содержит ошибки" description={<ul>{importResult.importErrors.map((item, index) => <li key={index}>Строка {item.line || '—'}: {item.message}</li>)}</ul>} />}
                {importResult?.items && <Alert style={{ marginTop: 16 }} type={importResult.emailsFailed ? 'warning' : 'success'} showIcon message={`Заявок создано: ${importResult.requestsCreated}; писем отправлено: ${importResult.emailsSent}`} description={importResult.emailsFailed ? `Не отправлено писем: ${importResult.emailsFailed}. Повторно загрузите CSV после исправления SMTP.` : 'Ссылки отправлены и действуют в течение заданного срока.'} />}
              </Card>
              <Card title="Студенты" bordered={false}>{students.length ? students.map((student) => renderUserRow(student, 'Студент', true, 'student', student.groupName || 'Группа не назначена')) : <Text type="secondary">Нет студентов</Text>}</Card>
              <Card title="Преподаватели" bordered={false}>{teachers.length ? teachers.map((teacher) => renderUserRow(teacher, 'Преподаватель', true, 'teacher', teacher.groupNames?.join(', ') || 'Группы не назначены')) : <Text type="secondary">Нет преподавателей</Text>}</Card>
            </>}
          </>
        )}
      </div>

      <Modal title={editTarget?.type === 'student' ? 'Редактирование студента' : 'Редактирование преподавателя'} open={Boolean(editTarget)} onCancel={() => setEditTarget(null)} onOk={() => editForm.submit()} okText="Сохранить" cancelText="Отмена" destroyOnClose>
        <Form form={editForm} layout="vertical" onFinish={saveEditor}>
          <Form.Item label="ФИО" name="fio" rules={[{ required: true, message: 'Введите ФИО' }]}><Input /></Form.Item>
          <Form.Item label="Номер телефона" name="phoneNumber" rules={[{ required: true, message: 'Введите номер телефона' }]}><Input /></Form.Item>
          {editTarget?.type === 'student' && userRole === 'ADMIN' && <Form.Item label="Группа" name="groupName" rules={[{ required: true, message: 'Выберите группу' }]}><Select placeholder="Группа" options={groups.map((group) => ({ value: group.name, label: group.name }))} /></Form.Item>}
          {editTarget?.type === 'teacher' && userRole === 'ADMIN' && <Form.Item label="Назначенные группы" name="groupNames"><Select mode="multiple" placeholder="Выберите группы" options={groups.map((group) => ({ value: group.name, label: group.name }))} /></Form.Item>}
        </Form>
      </Modal>
    </div>
  );
}
