UPDATE vendas
SET forma_pagamento = 'CARTAO_CREDITO'
WHERE UPPER(COALESCE(forma_pagamento, '')) = 'CARTAO';

UPDATE pagamentos
SET forma_pagamento = 'CARTAO_CREDITO'
WHERE UPPER(COALESCE(forma_pagamento, '')) = 'CARTAO';

UPDATE avulsos
SET forma_pagamento = 'CARTAO_CREDITO'
WHERE UPPER(COALESCE(forma_pagamento, '')) = 'CARTAO';

UPDATE avulso_pagamentos
SET forma_pagamento = 'CARTAO_CREDITO'
WHERE UPPER(COALESCE(forma_pagamento, '')) = 'CARTAO';
