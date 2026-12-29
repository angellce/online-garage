CREATE TABLE users (                                    -- КОРИСНИК (D2)
  id bigserial PRIMARY KEY,
  name varchar(120) NOT NULL,
  email varchar(160) NOT NULL UNIQUE,
  password_hash varchar(100),
  oauth_provider varchar(20),
  role varchar(10) NOT NULL CHECK (role IN ('BUYER','MANAGER')),
  phone varchar(30), size varchar(5), address varchar(200), city varchar(80),
  consent boolean NOT NULL DEFAULT false, consent_at timestamptz,
  source varchar(10) NOT NULL CHECK (source IN ('WEB','INSTAGRAM')),
  instagram_profile varchar(60)
);
CREATE TABLE pieces (                                   -- ПАРЧЕ (D1): no quantity, every piece is unique
  id bigserial PRIMARY KEY,
  title varchar(120) NOT NULL, description text,
  category varchar(10) NOT NULL CHECK (category IN ('TSHIRT','SWEATER','BODYSUIT','VEST','JACKET','COAT','TROUSERS','SKIRT','BAG')),
  size varchar(5) NOT NULL,
  price int NOT NULL CHECK (price > 0),
  item_condition varchar(60) NOT NULL,
  status varchar(10) NOT NULL CHECK (status IN ('AVAILABLE','RESERVED','SOLD')),
  image_url varchar(400) NOT NULL,
  instagram_post_id varchar(60)
);
CREATE INDEX pieces_recommendation ON pieces (status, size, category);
CREATE TABLE carts (                                    -- КОШНИЧКА (D3)
  id bigserial PRIMARY KEY,
  user_id bigint UNIQUE REFERENCES users,
  session_id varchar(40) UNIQUE,
  created_at timestamptz NOT NULL, expires_at timestamptz NOT NULL
);
CREATE TABLE cart_items (                               -- СТАВКА_КОШНИЧКА (D3)
  cart_id bigint NOT NULL REFERENCES carts,
  piece_id bigint NOT NULL UNIQUE REFERENCES pieces,    -- a piece can be in one cart only
  added_at timestamptz NOT NULL,
  from_recommendation boolean NOT NULL,
  PRIMARY KEY (cart_id, piece_id)
);
CREATE TABLE discounts (                                -- ПОПУСТ (D7)
  id bigserial PRIMARY KEY,
  user_id bigint REFERENCES users,
  code varchar(30) NOT NULL UNIQUE,
  type varchar(10) NOT NULL CHECK (type IN ('PERCENT','AMOUNT','LOYALTY')),
  value int NOT NULL CHECK (value > 0), min_amount int NOT NULL DEFAULT 0,
  valid_from date NOT NULL, valid_to date NOT NULL, active boolean NOT NULL DEFAULT true
);
CREATE TABLE orders (                                   -- НАРАЧКА (D4)
  id bigserial PRIMARY KEY,
  user_id bigint REFERENCES users,
  discount_id bigint REFERENCES discounts,
  created_at timestamptz NOT NULL,
  status varchar(10) NOT NULL CHECK (status IN ('CONFIRMED','PAID','SHIPPED','DELIVERED','RETURNED','CANCELLED')),
  items_total int NOT NULL, discount_amount int NOT NULL, delivery_price int NOT NULL, total int NOT NULL,
  payment_method varchar(5) NOT NULL CHECK (payment_method IN ('CARD','CASH')),
  recipient_name varchar(120) NOT NULL, recipient_email varchar(160) NOT NULL,
  phone varchar(30) NOT NULL, delivery_address varchar(300) NOT NULL,
  source varchar(15) NOT NULL CHECK (source IN ('WEB','INSTAGRAM_DM'))
);
CREATE TABLE order_items (                              -- СТАВКА_НАРАЧКА (D4)
  order_id bigint NOT NULL REFERENCES orders,
  piece_id bigint NOT NULL REFERENCES pieces,
  price int NOT NULL, from_recommendation boolean NOT NULL,
  PRIMARY KEY (order_id, piece_id)
);
CREATE TABLE payments (                                 -- ПЛАЌАЊЕ (D5)
  id bigserial PRIMARY KEY,
  order_id bigint NOT NULL UNIQUE REFERENCES orders,
  amount int NOT NULL,
  method varchar(5) NOT NULL CHECK (method IN ('CARD','CASH')),
  status varchar(10) NOT NULL CHECK (status IN ('PENDING','APPROVED','DECLINED','COLLECTED')),
  cpay_transaction_id varchar(60), created_at timestamptz NOT NULL
);
CREATE TABLE shipments (                                -- ПРАТКА (D6)
  id bigserial PRIMARY KEY,
  order_id bigint NOT NULL UNIQUE REFERENCES orders,
  courier varchar(60) NOT NULL, tracking_number varchar(30) NOT NULL UNIQUE,
  status varchar(20) NOT NULL CHECK (status IN ('CREATED','PICKED_UP','IN_TRANSIT','OUT_FOR_DELIVERY','FAILED_ATTEMPT','DELIVERED','RETURNING','RETURNED','CANCELLED')),
  attempts int NOT NULL DEFAULT 0, cash_to_collect int NOT NULL,
  created_at timestamptz NOT NULL, delivered_at timestamptz
);
