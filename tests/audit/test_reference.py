"""Contratos observados y regresiones deseadas sobre código Windows INTACTO.

Los xfail estrictos documentan defectos de la fuente, NO están aceptados para
Android. Las pruebas positivas no acreditan compatibilidad binaria con las APK.
"""
import base64
from concurrent.futures import ThreadPoolExecutor
from datetime import date, timedelta
from io import BytesIO
import json
from pathlib import Path
import socket
import sqlite3
import threading

import pytest

CORPUS = json.loads(Path(__file__).with_name('protocol-corpus.json').read_text())


def subset(actual, expected):
    if isinstance(expected, dict):
        for key, value in expected.items():
            assert key in actual, key
            subset(actual[key], value)
    elif isinstance(expected, list):
        assert len(actual) == len(expected)
        for a, e in zip(actual, expected):
            subset(a, e)
    else:
        assert actual == expected


@pytest.fixture
def seeded(system):
    from PIL import Image
    s = system
    picture = s.tmp_path / 'taco.jpg'
    Image.new('RGB', (800, 600), (32, 96, 160)).save(picture)
    s.category = s.catalog.add_category('Comida')
    s.product = s.catalog.add_product('Taco', 100, s.category, str(picture))
    s.waiter = s.waiters.add_waiter('Ana', '1234', 'mesero')
    s.cook = s.waiters.add_waiter('Luis', '4321', 'cocina')
    s.customer = s.customers.register('María', '9981234567')
    s.comandas.add_table('Mesa 1')
    s.order = s.comandas.create_comanda(
        [{'product_id': s.product, 'name': 'Taco', 'qty': 1}],
        waiter_id=s.waiter['id'], table_name='Mesa 1',
        created_by_id=s.waiter['id'], created_by_role='mesero')
    return s


@pytest.mark.parametrize('case', CORPUS, ids=lambda c: c['request']['action'])
def test_legacy_action_contract(seeded, case):
    response = seeded.server.handle(case['request'], source='192.168.10.2')
    subset(response, case['expected'])
    assert len((json.dumps(response, ensure_ascii=False) + '\n').encode()) <= 65536


def exchange(server, raw):
    """Socket TCP real IPv4 en loopback; no Wi-Fi ni listener Android."""
    listener = socket.socket()
    listener.bind(('127.0.0.1', 0))
    listener.listen(1)
    listener.settimeout(3)
    client = socket.create_connection(listener.getsockname(), timeout=3)
    accepted, address = listener.accept()
    listener.close()
    thread = threading.Thread(target=server._serve_client, args=(accepted, address))
    thread.start()
    try:
        client.sendall(raw)
        client.shutdown(socket.SHUT_WR)
        data = b''
        while True:
            chunk = client.recv(4096)
            if not chunk:
                break
            data += chunk
        assert data.endswith(b'\n')
        assert data.count(b'\n') == 1
        return json.loads(data.decode())
    finally:
        client.close()
        thread.join(timeout=4)
        assert not thread.is_alive()


def test_tcp_utf8_one_request_per_connection(seeded):
    result = exchange(seeded.server, b'{"action":"ping"}\n{"action":"unknown"}\n')
    assert result['ok'] is True
    assert result['app'] == 'Restaurante Pro'


def test_tcp_invalid_json(system):
    result = exchange(system.server, b'{not-json}\n')
    assert result['ok'] is False
    assert 'Petición inválida' in result['message']


def test_network_token_before_actions(system):
    system.settings.set('comandas.token', 'test-network-token')
    for case in CORPUS:
        response = system.server.handle(case['request'])
        assert response == {'ok': False, 'message': 'PIN incorrecto.'}
    assert system.server.handle({'action': 'ping', 'token': 'test-network-token'})['ok']


def test_sync_unchanged_and_image_bounds(seeded):
    s = seeded
    menu = s.server.handle({'action': 'menu'})
    result = s.server.handle({'action': 'sync', 'menu_version': menu['menu_version']})
    assert result['changed'] is False
    assert 'products' not in result
    from PIL import Image
    response = s.server.handle({'action': 'product_image', 'product_id': s.product})
    assert len(response['image_base64']) <= 56000
    with Image.open(BytesIO(base64.b64decode(response['image_base64']))) as img:
        assert img.format == 'JPEG'
        assert max(img.size) <= 512
    s.catalog.update_product(s.product, 'Taco especial', 110, s.category)
    assert s.server.handle({'action': 'menu'})['menu_version'] != menu['menu_version']


def test_snapshot_above_incremental_limit(system):
    s = system
    for _ in range(85):
        s.comandas.create_comanda([{'name': 'Taco'}])
    full = s.server.handle({'action': 'comandas', 'since_id': 0, 'exclude_delivered': True})
    incremental = s.server.handle({'action': 'comandas', 'since_id': 1})
    assert full['full'] is True
    assert len(full['comandas']) == 85
    assert len(incremental['comandas']) == 80
    too_large = s.server._fit_comandas({'ok': True, 'comandas': [{'items': 'á' * 40000}]})
    assert too_large['ok'] is False
    assert 'comandas' not in too_large  # no una foto exitosa mutilada


def test_revocation_status_ownership_and_id_stability(seeded):
    s = seeded
    shared = s.comandas.create_comanda([{'name': 'Pedido local'}], waiter_id=1)
    s.comandas.set_status(shared['id'], 'lista', kitchen_id=2)
    reset = s.waiters.reset_user_data(1, 'mesero')
    assert reset['deleted_count'] == 1
    assert s.waiters.reset_user_data(1, 'mesero')['deleted_count'] == 0
    assert s.comandas.get_comanda(shared['id'])['kitchen_id'] == 2
    s.waiters.delete_waiter(1)
    status = s.server.handle({'action': 'user_status', 'user_id': 1, 'role': 'mesero'})
    assert status['registered'] is False
    assert s.server.handle({'action': 'menu', 'user_id': 1})['session_revoked'] is True
    new = s.waiters.add_waiter('Nueva', '1234')
    assert new['id'] > 2
    assert s.comandas.get_comanda(shared['id'])['waiter_id'] == 0


def test_invalid_user_status_not_deletion(system):
    for uid, role in [('invalid', 'mesero'), (True, 'cocina'), (1, 'admin')]:
        response = system.server.handle({'action': 'user_status', 'user_id': uid, 'role': role})
        assert response['ok'] is False
        assert 'registered' not in response


def cart(s, quantity=1):
    return [{'product_id': s.product, 'name': 'Taco', 'unit_price': 100, 'quantity': quantity}]


def test_checkout_calculation_and_cash_cut(seeded):
    s = seeded
    session = s.sales.open_session(500)
    result = s.sales.checkout(cart(s, 2), 'mesa', 'efectivo', discount=20, tip=10, paid=250)
    subset(result['sale'], {'subtotal': 200, 'discount': 20, 'tax': 28.8, 'total': 218.8, 'change': 31.2})
    cut = s.sales.close_session(session['id'], 718.8)
    assert cut['difference'] == 0


def test_sale_inventory_rollback(seeded):
    s = seeded
    ing = s.inventory.add_ingredient('Tortilla', 'pza', stock=10)
    s.catalog.set_recipe(s.product, [(ing, 2)])
    s.sales.open_session(0)
    # Un FK inválido en la SEGUNDA partida debe revertir venta y consumo de la primera.
    items = cart(s) + [{'product_id': 99999, 'name': 'No existe', 'unit_price': 1, 'quantity': 1}]
    with pytest.raises(sqlite3.IntegrityError):
        s.sales.checkout(items, 'mesa', 'efectivo')
    assert s.db.one('SELECT COUNT(*) n FROM sales')['n'] == 0
    assert s.inventory.get_ingredient(ing)['stock'] == 10
    assert s.db.one("SELECT COUNT(*) n FROM movements WHERE type='venta'")['n'] == 0


def test_inventory_fefo_and_purchase(seeded):
    s = seeded
    ing = s.inventory.add_ingredient('Carne', 'kg', min_stock=2, ideal_stock=8)
    late = (date.today() + timedelta(days=20)).isoformat()
    early = (date.today() + timedelta(days=2)).isoformat()
    s.inventory.register_movement(ing, 'entrada', 3, expiration=late, lot_number='late')
    s.inventory.register_movement(ing, 'entrada', 2, expiration=early, lot_number='early')
    s.inventory.register_movement(ing, 'salida', 4)
    lots = {l['lot_number']: l['quantity'] for l in s.inventory.list_lots(ing, only_active=False)}
    assert lots == {'late': 1, 'early': 0}
    suggested = s.shopping.suggested_items()
    assert suggested[0]['quantity'] == 7
    lid = s.shopping.create_list(suggested)
    assert s.shopping.convert_to_entries(lid)['created'] == 1
    assert s.inventory.get_ingredient(ing)['stock'] == 8
    from app.core.services.validators import ValidationError
    with pytest.raises(ValidationError):
        s.shopping.convert_to_entries(lid)


def test_supplier_rename_expenses_and_alerts(seeded):
    s = seeded
    supplier = s.business.add_supplier('Proveedor', email='ventas@example.test')
    ing = s.inventory.add_ingredient('Arroz', 'kg', min_stock=2, supplier='Proveedor')
    s.business.update_supplier(supplier['id'], 'Proveedor nuevo')
    assert s.inventory.get_ingredient(ing)['supplier'] == 'Proveedor nuevo'
    s.business.add_expense('Compra local', 50, supplier_id=supplier['id'])
    assert s.business.expense_summary()['total'] == 50
    alert = s.alerts.collect()[0]
    s.alerts.dismiss(alert)
    assert s.alerts.collect() == []
    s.inventory.register_movement(ing, 'entrada', 1)
    assert len(s.alerts.collect()) == 1


def test_schema_migrations_repeatable(system):
    from app.core.migrations import run_migrations
    assert run_migrations(system.db, log=lambda _: None) == 10
    assert system.db.query('PRAGMA foreign_key_check') == []
    assert list(system.db.one('PRAGMA integrity_check').values()) == ['ok']
    assert len(system.db.query("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")) == 19


def test_customer_points_positive_flow(seeded):
    s = seeded
    s.settings.set('loyalty.enabled', True)
    s.sales.open_session(0)
    result = s.sales.checkout(cart(s, 2), 'llevar', 'tarjeta', customer_id=1)
    assert result['sale']['points_earned'] == 2
    assert s.customers.get_customer(1)['points'] == 2
    assert len(s.customers.points_history(1)) == 1
    s.customers.delete_customer(1)
    assert s.sales.get_sale(result['sale']['id'])['customer_id'] is None


def test_escpos_bytes_no_physical_print():
    from app.printing.escpos import build_escpos
    data = build_escpos('Prueba á ñ', show_logo=False, open_drawer=True, auto_cut=True)
    assert data.startswith(b'\x1b@')
    assert b'\x1bp\x00\x19\xfa' in data
    assert data.endswith(b'\x1dVB\x00')


@pytest.mark.xfail(strict=True, raises=AssertionError, reason='AUD-01: new_comanda ignora operation_id; el legado no garantiza deduplicación')
def test_required_operation_idempotency(seeded):
    request = {'action': 'new_comanda', 'operation_id': 'audit-operation-1', 'items': [{'name': 'Taco'}]}
    a = seeded.server.handle(request)
    b = seeded.server.handle(request)
    assert a['id'] == b['id']


@pytest.mark.xfail(strict=True, raises=AssertionError, reason='AUD-02: puntos se aplican DESPUÉS del COMMIT de venta')
def test_required_loyalty_failure_rolls_back_sale(seeded, monkeypatch):
    s = seeded
    s.sales.open_session(0)
    def fail(*args):
        raise sqlite3.OperationalError('Fallo de escritura inyectado en puntos')
    monkeypatch.setattr(s.customers, 'award_for_sale', fail)
    with pytest.raises(sqlite3.OperationalError):
        s.sales.checkout(cart(s), 'mesa', 'efectivo', customer_id=1)
    assert s.db.one('SELECT COUNT(*) n FROM sales')['n'] == 0


@pytest.mark.xfail(strict=True, raises=AssertionError, reason='AUD-03: copy2 de .db abierto no incorpora el WAL')
def test_required_backup_includes_committed_wal(seeded):
    from app.core.backup import BackupManager
    s = seeded
    backup = BackupManager(lambda: s.db.path, lambda: s.tmp_path / 'backups').backup_now()
    with sqlite3.connect(backup) as conn:
        try:
            count = conn.execute('SELECT COUNT(*) FROM products').fetchone()[0]
        except sqlite3.DatabaseError:
            count = -1
    assert count == 1


@pytest.mark.xfail(strict=True, raises=AssertionError, reason='AUD-04: sesión declarada no autentica identidad ni autoriza acciones por rol')
def test_required_proof_of_identity(seeded):
    # Nunca hubo login; declarar un id ajeno debería ser insuficiente.
    response = seeded.server.handle({'action': 'set_status', 'id': 1, 'status': 'cancelada', 'user_id': 2, 'role': 'mesero'}, source='192.168.10.99')
    assert response['ok'] is False


@pytest.mark.xfail(strict=True, raises=AssertionError, reason='AUD-05: MAX(id) fuera del lock de creación puede devolver la comanda ajena')
def test_required_concurrent_comanda_returns_own_id(system, monkeypatch):
    s = system
    barrier = threading.Barrier(2, timeout=5)
    last_id = s.comandas._last_id
    def concurrent_last_id():
        barrier.wait()
        return last_id()
    monkeypatch.setattr(s.comandas, '_last_id', concurrent_last_id)
    with ThreadPoolExecutor(max_workers=2) as pool:
        results = list(pool.map(lambda name: s.comandas.create_comanda([{'name': name}]), ['A', 'B']))
    assert s.db.one('SELECT COUNT(*) n FROM comandas')['n'] == 2
    assert len({result['id'] for result in results}) == 2
