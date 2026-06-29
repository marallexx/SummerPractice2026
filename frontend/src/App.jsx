import React, { useState, useEffect } from 'react';
import { Table, Select, Card, Button, Modal, Form, Input, message, Spin, Tabs } from 'antd';
import axios from 'axios';

const API_BASE = 'http://localhost:8080/api/v1';

export default function App() {
  const [users, setUsers] = useState([]);
  const [currentUser, setCurrentUser] = useState(null);
  const [students, setStudents] = useState([]);
  const [teachers, setTeachers] = useState([]); // Новое состояние для учителей
  const [loading, setLoading] = useState(true);

  const [isStudentModalOpen, setIsStudentModalOpen] = useState(false);
  const [isTeacherModalOpen, setIsTeacherModalOpen] = useState(false);
  const [editingStudent, setEditingStudent] = useState(null);
  const [editingTeacher, setEditingTeacher] = useState(null);

  const [studentForm] = Form.useForm();
  const [teacherForm] = Form.useForm();

  const fetchUsers = async () => {
    try {
      const response = await axios.get(`${API_BASE}/users`);
      const data = response.data || [];
      setUsers(data);
      if (data.length > 0) {
        setCurrentUser(data[0]);
      }
    } catch (error) {
      message.error('Не удалось загрузить пользователей');
    } finally {
      setLoading(false);
    }
  };

  const fetchData = async (user) => {
    if (!user) return;
    const reqKey = { params: { Role: user.role, UserId: user.id } };

    try {
      const res = await axios.get(`${API_BASE}/students`, reqKey);
      setStudents(res.data || []);
    } catch (e) {
      setStudents([]);
    }

    try {
      const res = await axios.get(`${API_BASE}/teachers`, reqKey);
      setTeachers(res.data || []);
    } catch (e) {
      setTeachers([]);
    }
  };

  useEffect(() => { fetchUsers(); }, []);
  useEffect(() => { if (currentUser) fetchData(currentUser); }, [currentUser]);

  const handleUpdateStudent = async (values) => {
    try {
      await axios.put(`${API_BASE}/students`,
        { ...editingStudent, ...values },
        { params: { mockRole: currentUser.role, mockUserId: currentUser.id } }
      );
      message.success('Данные студента обновлены');
      setIsStudentModalOpen(false);
      fetchData(currentUser);
    } catch (error) {
      message.error('Ошибка: ' + (error.response?.data?.message || error.message));
    }
  };

  const handleUpdateTeacher = async (values) => {
    try {
      const groupNames = values.groupNames ? values.groupNames.split(',').map(g => g.trim()) : [];
      await axios.put(`${API_BASE}/teachers`,
        { ...editingTeacher, ...values, groupNames },
        { params: { mockRole: currentUser.role, mockUserId: currentUser.id } }
      );
      message.success('Данные преподавателя обновлены');
      setIsTeacherModalOpen(false);
      fetchData(currentUser);
    } catch (error) {
      message.error('Ошибка: ' + (error.response?.data?.message || error.message));
    }
  };

  const studentColumns = [
    { title: 'ID', dataIndex: 'id', key: 'id', width: 60 },
    { title: 'ФИО', dataIndex: 'fio', key: 'fio' },
    { title: 'Группа', dataIndex: 'groupName', key: 'groupName' },
    { title: 'Телефон', dataIndex: 'phoneNumber', key: 'phoneNumber' },
    {
      title: 'Действия', key: 'actions', width: 120,
      render: (_, r) => <Button type="link" onClick={() => {
        setEditingStudent(r);
        studentForm.setFieldsValue(r);
        setIsStudentModalOpen(true);
      }}>Редактировать</Button>
    }
  ];

  const teacherColumns = [
    { title: 'ID', dataIndex: 'id', key: 'id', width: 60 },
    { title: 'ФИО', dataIndex: 'fio', key: 'fio' },
    { title: 'Группы', dataIndex: 'groupNames', key: 'groupNames', render: (gn) => gn?.join(', ') || '—' },
    { title: 'Телефон', dataIndex: 'phoneNumber', key: 'phoneNumber' },
    {
      title: 'Действия', key: 'actions', width: 120,
      render: (_, r) => <Button type="link" onClick={() => {
        setEditingTeacher(r);
        teacherForm.setFieldsValue({ ...r, groupNames: r.groupNames?.join(', ') });
        setIsTeacherModalOpen(true);
      }}>Редактировать</Button>
    }
  ];

  if (loading) {
    return (
      <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', minHeight: '100vh' }}>
        <Spin size="large" tip="Загрузка приложения..." />
      </div>
    );
  }

  return (
    <div style={{ display: 'flex', justifyContent: 'center', backgroundColor: '#f9f9f9', minHeight: '100vh', padding: '40px 16px' }}>
      <div style={{ width: '100%', maxWidth: '760px', display: 'flex', flexDirection: 'column', gap: '24px' }}>

        <Card title="Выберите пользователя:" bordered={false} style={{ borderRadius: '12px', boxShadow: '0 2px 8px rgba(0,0,0,0.04)' }}>
          <Select style={{ width: '100%' }} value={currentUser ? users.indexOf(currentUser) : undefined} onChange={(idx) => setCurrentUser(users[idx])}>
            {users.map((u, i) => (
              <Select.Option key={i} value={i}>{u.fio} — Роль: <b>{u.role}</b></Select.Option>
            ))}
          </Select>
        </Card>

        <Card title={`Панель управления'}`} bordered={false} style={{ borderRadius: '12px', boxShadow: '0 2px 8px rgba(0,0,0,0.04)' }}>
          <Tabs defaultActiveKey="1">
            <Tabs.TabPane tab="Студенты" key="1">
              <Table dataSource={students} columns={studentColumns} rowKey="id" pagination={false} locale={{ emptyText: 'Нет доступных студентов' }} />
            </Tabs.TabPane>

            {(currentUser?.role === 'ADMIN' || currentUser?.role === 'TEACHER') && (
              <Tabs.TabPane tab="Преподаватели" key="2">
                <Table dataSource={teachers} columns={teacherColumns} rowKey="id" pagination={false} locale={{ emptyText: 'Нет доступных преподавателей' }} />
              </Tabs.TabPane>
            )}
          </Tabs>
        </Card>

        <Modal title="Редактирование студента" open={isStudentModalOpen} onOk={studentForm.submit} onCancel={() => setIsStudentModalOpen(false)}>
          <Form form={studentForm} layout="vertical" onFinish={handleUpdateStudent}>
            <Form.Item name="fio" label="ФИО" rules={[{ required: true }]}><Input /></Form.Item>
            <Form.Item name="phoneNumber" label="Телефон"><Input /></Form.Item>
            {currentUser?.role !== 'STUDENT' && <Form.Item name="groupName" label="Группа"><Input /></Form.Item>}
          </Form>
        </Modal>

        <Modal title="Редактирование преподавателя" open={isTeacherModalOpen} onOk={teacherForm.submit} onCancel={() => setIsTeacherModalOpen(false)}>
          <Form form={teacherForm} layout="vertical" onFinish={handleUpdateTeacher}>
            <Form.Item name="fio" label="ФИО" rules={[{ required: true }]}><Input /></Form.Item>
            <Form.Item name="phoneNumber" label="Телефон"><Input /></Form.Item>
            {currentUser?.role === 'ADMIN' && (
              <Form.Item name="groupNames" label="Группы (через запятую)"><Input placeholder="VM-21, VM-22" /></Form.Item>
            )}
          </Form>
        </Modal>

      </div>
    </div>
  );
}