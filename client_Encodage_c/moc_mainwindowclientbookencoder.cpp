







#include "mainwindowclientbookencoder.h"
#include <QtCore/qbytearray.h>
#include <QtCore/qmetatype.h>
#if !defined(Q_MOC_OUTPUT_REVISION)
#error "The header file 'mainwindowclientbookencoder.h' doesn't include <QObject>."
#elif Q_MOC_OUTPUT_REVISION != 67
#error "This file was generated using the moc from 5.12.5. It"
#error "cannot be used with the include files from this version of Qt."
#error "(The moc has changed too much.)"
#endif

QT_BEGIN_MOC_NAMESPACE
QT_WARNING_PUSH
QT_WARNING_DISABLE_DEPRECATED
struct qt_meta_stringdata_MainWindowClientBookEncoder_t {
    QByteArrayData data[9];
    char stringdata0[226];
};
#define QT_MOC_LITERAL(idx, ofs, len) \
    Q_STATIC_BYTE_ARRAY_DATA_HEADER_INITIALIZER_WITH_OFFSET(len, \
    qptrdiff(offsetof(qt_meta_stringdata_MainWindowClientBookEncoder_t, stringdata0) + ofs \
        - idx * sizeof(QByteArrayData)) \
    )
static const qt_meta_stringdata_MainWindowClientBookEncoder_t qt_meta_stringdata_MainWindowClientBookEncoder = {
    {
QT_MOC_LITERAL(0, 0, 27),
QT_MOC_LITERAL(1, 28, 30),
QT_MOC_LITERAL(2, 59, 0),
QT_MOC_LITERAL(3, 60, 31),
QT_MOC_LITERAL(4, 92, 28),
QT_MOC_LITERAL(5, 121, 26),
QT_MOC_LITERAL(6, 148, 24),
QT_MOC_LITERAL(7, 173, 25),
QT_MOC_LITERAL(8, 199, 26)

    },
    "MainWindowClientBookEncoder\0"
    "on_pushButtonAddAuthor_clicked\0\0"
    "on_pushButtonAddSubject_clicked\0"
    "on_pushButtonAddBook_clicked\0"
    "on_pushButtonClear_clicked\0"
    "on_actionLogin_triggered\0"
    "on_actionLogout_triggered\0"
    "on_actionQuitter_triggered"
};
#undef QT_MOC_LITERAL

static const uint qt_meta_data_MainWindowClientBookEncoder[] = {


       8,
       0,
       0,    0,
       7,   14,
       0,    0,
       0,    0,
       0,    0,
       0,
       0,


       1,    0,   49,    2, 0x08  ,
       3,    0,   50,    2, 0x08  ,
       4,    0,   51,    2, 0x08  ,
       5,    0,   52,    2, 0x08  ,
       6,    0,   53,    2, 0x08  ,
       7,    0,   54,    2, 0x08  ,
       8,    0,   55,    2, 0x08  ,


    QMetaType::Void,
    QMetaType::Void,
    QMetaType::Void,
    QMetaType::Void,
    QMetaType::Void,
    QMetaType::Void,
    QMetaType::Void,

       0
};

void MainWindowClientBookEncoder::qt_static_metacall(QObject *_o, QMetaObject::Call _c, int _id, void **_a)
{
    if (_c == QMetaObject::InvokeMetaMethod) {
        auto *_t = static_cast<MainWindowClientBookEncoder *>(_o);
        Q_UNUSED(_t)
        switch (_id) {
        case 0: _t->on_pushButtonAddAuthor_clicked(); break;
        case 1: _t->on_pushButtonAddSubject_clicked(); break;
        case 2: _t->on_pushButtonAddBook_clicked(); break;
        case 3: _t->on_pushButtonClear_clicked(); break;
        case 4: _t->on_actionLogin_triggered(); break;
        case 5: _t->on_actionLogout_triggered(); break;
        case 6: _t->on_actionQuitter_triggered(); break;
        default: ;
        }
    }
    Q_UNUSED(_a);
}

QT_INIT_METAOBJECT const QMetaObject MainWindowClientBookEncoder::staticMetaObject = { {
    &QMainWindow::staticMetaObject,
    qt_meta_stringdata_MainWindowClientBookEncoder.data,
    qt_meta_data_MainWindowClientBookEncoder,
    qt_static_metacall,
    nullptr,
    nullptr
} };


const QMetaObject *MainWindowClientBookEncoder::metaObject() const
{
    return QObject::d_ptr->metaObject ? QObject::d_ptr->dynamicMetaObject() : &staticMetaObject;
}

void *MainWindowClientBookEncoder::qt_metacast(const char *_clname)
{
    if (!_clname) return nullptr;
    if (!strcmp(_clname, qt_meta_stringdata_MainWindowClientBookEncoder.stringdata0))
        return static_cast<void*>(this);
    return QMainWindow::qt_metacast(_clname);
}

int MainWindowClientBookEncoder::qt_metacall(QMetaObject::Call _c, int _id, void **_a)
{
    _id = QMainWindow::qt_metacall(_c, _id, _a);
    if (_id < 0)
        return _id;
    if (_c == QMetaObject::InvokeMetaMethod) {
        if (_id < 7)
            qt_static_metacall(this, _c, _id, _a);
        _id -= 7;
    } else if (_c == QMetaObject::RegisterMethodArgumentMetaType) {
        if (_id < 7)
            *reinterpret_cast<int*>(_a[0]) = -1;
        _id -= 7;
    }
    return _id;
}
QT_WARNING_POP
QT_END_MOC_NAMESPACE
